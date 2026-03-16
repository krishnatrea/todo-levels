package com.example.todo.service;

import com.example.todo.entity.Todo;
import com.example.todo.entity.User;
import com.example.todo.repository.TodoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class TodoService {

    @Autowired
    private TodoRepository todoRepository;

    public List<Todo> getAllTodos(User user) {
        return todoRepository.findByUser(user);
    }

    public Optional<Todo> getTodoById(Long id, User user) {
        return todoRepository.findById(id).filter(todo -> todo.getUser().equals(user));
    }

    public Todo createTodo(Todo todo, User user) {
        todo.setUser(user);
        return todoRepository.save(todo);
    }

    public Todo updateTodo(Long id, Todo todoDetails, User user) {
        Todo todo = todoRepository.findById(id).filter(t -> t.getUser().equals(user)).orElseThrow();
        todo.setTitle(todoDetails.getTitle());
        todo.setDescription(todoDetails.getDescription());
        todo.setCompleted(todoDetails.isCompleted());
        return todoRepository.save(todo);
    }

    public void deleteTodo(Long id, User user) {
        Todo todo = todoRepository.findById(id).filter(t -> t.getUser().equals(user)).orElseThrow();
        todoRepository.delete(todo);
    }

    public List<Todo> getTodosByCompleted(User user, boolean completed) {
        return todoRepository.findByUserAndCompleted(user, completed);
    }
}