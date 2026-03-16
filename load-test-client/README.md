# Load Test Client

Separate load testing client for the Todo API, designed to run on a different server than the application.

## Prerequisites

- Java 17+
- Maven 3.6+
- k6 (for JavaScript load testing)

## Running Java Load Test

1. Build the project:
   ```bash
   mvn clean compile
   ```

2. Run the load test:
   ```bash
   mvn exec:java -Dexec.mainClass="com.example.loadtest.LoadTestClient" -DBASE_URL=http://your-app-server:8080
   ```

   Or set environment variable:
   ```bash
   export BASE_URL=http://your-app-server:8080
   mvn exec:java -Dexec.mainClass="com.example.loadtest.LoadTestClient"
   ```

## Running k6 Load Test

1. Install k6: https://k6.io/docs/get-started/installation/

2. Run the test:
   ```bash
   BASE_URL=http://your-app-server:8080 k6 run load-test.js
   ```

## Configuration

- **BASE_URL**: Set to the URL of your Todo API server (default: http://localhost:8080)
- Adjust `concurrentUsers` and `requestsPerUser` in the Java client for different load levels
- Modify k6 script options for different scenarios

## Metrics Collected

- Requests per second
- Average response time
- Success/error rates
- Throughput

The client simulates realistic user behavior: registration, login, and todo CRUD operations.