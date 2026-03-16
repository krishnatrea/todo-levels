package com.example.todo.controller;

import com.example.todo.entity.Todo;
import com.example.todo.entity.User;
import com.example.todo.service.TodoService;
import com.example.todo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/todos")
public class TodoController {

    @Autowired
    private TodoService todoService;

    @Autowired
    private UserService userService;

    private User getCurrentUser(Authentication authentication) {
        String username = authentication.getName();
        return userService.findByUsername(username).orElseThrow();
    }

    @GetMapping
    public List<Todo> getAllTodos(Authentication authentication) {
        User user = getCurrentUser(authentication);
        return todoService.getAllTodos(user);
    }

    @GetMapping("/{id}")
    public Todo getTodoById(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);
        return todoService.getTodoById(id, user).orElseThrow();
    }

    @PostMapping
    public Todo createTodo(@Valid @RequestBody Todo todo, Authentication authentication) {
        User user = getCurrentUser(authentication);
        return todoService.createTodo(todo, user);
    }

    @PutMapping("/{id}")
    public Todo updateTodo(@PathVariable Long id, @Valid @RequestBody Todo todo, Authentication authentication) {
        User user = getCurrentUser(authentication);
        return todoService.updateTodo(id, todo, user);
    }

    @DeleteMapping("/{id}")
    public void deleteTodo(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);
        todoService.deleteTodo(id, user);
    }

    @GetMapping("/completed/{completed}")
    public List<Todo> getTodosByCompleted(@PathVariable boolean completed, Authentication authentication) {
        User user = getCurrentUser(authentication);
        return todoService.getTodosByCompleted(user, completed);
    }
}