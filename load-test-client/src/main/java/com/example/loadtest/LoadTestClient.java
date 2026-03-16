package com.example.todo.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.List;
import java.util.ArrayList;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.HashMap;

public class LoadTestClient {

    private static final String BASE_URL = System.getProperty("BASE_URL", "http://localhost:8080");
    private static final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final AtomicInteger requestCount = new AtomicInteger(0);
    private static final AtomicLong totalResponseTime = new AtomicLong(0);
    private static final AtomicInteger successCount = new AtomicInteger(0);
    private static final AtomicInteger errorCount = new AtomicInteger(0);

    public static void main(String[] args) throws Exception {
        int concurrentUsers = 100; // Adjust for load
        int requestsPerUser = 10; // Total requests: 100 * 10 = 1000, scale up for 10K
        int totalRequests = concurrentUsers * requestsPerUser;

        System.out.println("Starting load test with " + concurrentUsers + " concurrent users, " + requestsPerUser + " requests each");
        System.out.println("Total expected requests: " + totalRequests);

        long startTime = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(concurrentUsers);

        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (int i = 0; i < concurrentUsers; i++) {
            final int userId = i;
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    simulateUserActions(userId, requestsPerUser);
                } catch (Exception e) {
                    System.err.println("Error in user " + userId + ": " + e.getMessage());
                }
            }, executor);
            futures.add(future);
        }

        // Wait for all to complete
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // Calculate metrics
        int totalReq = requestCount.get();
        int successes = successCount.get();
        int errors = errorCount.get();
        long avgResponseTime = totalReq > 0 ? totalResponseTime.get() / totalReq : 0;
        double rps = totalReq / (duration / 1000.0);

        System.out.println("\n=== Load Test Results ===");
        System.out.println("Duration: " + duration + " ms");
        System.out.println("Total Requests: " + totalReq);
        System.out.println("Successful Requests: " + successes);
        System.out.println("Failed Requests: " + errors);
        System.out.println("Requests per Second: " + String.format("%.2f", rps));
        System.out.println("Average Response Time: " + avgResponseTime + " ms");
        System.out.println("Throughput: " + (successes / (duration / 1000.0)) + " successful req/sec");
    }

    private static void simulateUserActions(int userId, int numRequests) throws Exception {
        // Register user
        String username = "testuser" + userId;
        String password = "password123";
        String email = username + "@example.com";

        Map<String, String> registerData = Map.of(
            "username", username,
            "email", email,
            "password", password
        );

        sendRequest("POST", "/api/auth/register", registerData, null);

        // Login
        Map<String, String> loginData = Map.of(
            "username", username,
            "password", password
        );

        HttpResponse<String> loginResponse = sendRequest("POST", "/api/auth/login", loginData, null);
        String token = null;
        if (loginResponse.statusCode() == 200) {
            Map<String, Object> response = objectMapper.readValue(loginResponse.body(), Map.class);
            token = (String) response.get("token");
        }

        if (token == null) {
            System.err.println("Failed to login for user " + userId);
            return;
        }

        // Perform todo operations
        for (int i = 0; i < numRequests; i++) {
            Map<String, Object> todoData = Map.of(
                "title", "Todo " + i + " for user " + userId,
                "description", "Description " + i,
                "completed", i % 2 == 0
            );

            // Create todo
            HttpResponse<String> createResponse = sendRequest("POST", "/api/todos", todoData, token);
            if (createResponse.statusCode() == 200) {
                Map<String, Object> createdTodo = objectMapper.readValue(createResponse.body(), Map.class);
                Long todoId = ((Number) createdTodo.get("id")).longValue();

                // Update todo
                Map<String, Object> updateData = Map.of(
                    "title", "Updated Todo " + i,
                    "description", "Updated Description " + i,
                    "completed", true
                );
                sendRequest("PUT", "/api/todos/" + todoId, updateData, token);

                // Get todos
                sendRequest("GET", "/api/todos", null, token);
            }
        }
    }

    private static HttpResponse<String> sendRequest(String method, String path, Object body, String token) throws Exception {
        long start = System.nanoTime();

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(30));

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        if (body != null) {
            builder.header("Content-Type", "application/json")
                   .method(method, HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        HttpRequest request = builder.build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        long end = System.nanoTime();
        long responseTime = (end - start) / 1_000_000; // ms

        requestCount.incrementAndGet();
        totalResponseTime.addAndGet(responseTime);

        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            successCount.incrementAndGet();
        } else {
            errorCount.incrementAndGet();
        }

        return response;
    }
}