# Todo API

A simple Todo API built with Spring Boot, using MySQL database, JWT authentication, and Docker.

## Prerequisites

- Docker
- Docker Compose

## Running the Application

1. Clone or navigate to the project directory.

2. Run the following command to start the application and database:

   ```bash
   docker-compose up --build
   ```

3. The API will be available at `http://localhost:8080`

## Authentication

First, register a user:

POST /api/auth/register
```json
{
  "username": "testuser",
  "email": "test@example.com",
  "password": "password"
}
```

Then, login to get JWT token:

POST /api/auth/login
```json
{
  "username": "testuser",
  "password": "password"
}
```

Use the token in Authorization header: `Bearer <token>`

## API Endpoints

All todo endpoints require authentication.

- `GET /api/todos` - Get all todos for current user
- `GET /api/todos/{id}` - Get a todo by ID
- `POST /api/todos` - Create a new todo
- `PUT /api/todos/{id}` - Update a todo
- `DELETE /api/todos/{id}` - Delete a todo
- `GET /api/todos/completed/{completed}` - Get todos by completion status

## Example Request

POST /api/todos
```json
{
  "title": "Sample Todo",
  "description": "This is a sample todo",
  "completed": false
}
```

## Database Indexes

- User: email, username
- Todo: user_id, completed

## Load Testing

The load testing clients have been moved to a separate `load-test-client/` folder to allow running tests from a different server than the application.

See `load-test-client/README.md` for detailed instructions on running load tests against your API server.

### Quick Start

1. **k6 Load Test**:
   ```bash
   cd load-test-client
   BASE_URL=http://your-app-server:8080 k6 run load-test.js
   ```

2. **Java Load Test**:
   ```bash
   cd load-test-client
   mvn exec:java -Dexec.mainClass="com.example.loadtest.LoadTestClient" -DBASE_URL=http://your-app-server:8080
   ```

## Monitoring with Prometheus + Grafana

### Setup

1. Start the application:
   ```bash
   docker-compose up -d
   ```

2. Start the monitoring stack:
   ```bash
   docker-compose -f monitoring-compose.yml up -d
   ```

3. Access:
   - Grafana: http://localhost:3000 (admin/admin)
   - Prometheus: http://localhost:9090

4. Add Prometheus as data source in Grafana (URL: http://prometheus:9090)

5. Create dashboards for application and MySQL metrics.

### Key Metrics to Monitor

- **Application Memory**: `jvm_memory_used_bytes{area="heap"}`
- **CPU**: `system_cpu_usage`
- **HTTP Requests**: `http_server_requests_seconds_count`
- **Database Connections**: `hikaricp_connections_active`, `hikaricp_connections_idle`
- **MySQL Metrics**:
  - Connections: `mysql_global_status_threads_connected`
  - Queries: `mysql_global_status_queries`
  - Slow Queries: `mysql_global_status_slow_queries`
  - InnoDB Buffer Pool: `mysql_global_status_innodb_buffer_pool_pages_total`
- **Garbage Collection**: `jvm_gc_pause_seconds_count`

### Custom Dashboard Example

Create panels with queries like:

```
rate(http_server_requests_seconds_count[5m])
histogram_quantile(0.95, rate(http_server_requests_seconds_bucket[5m]))
jvm_memory_used_bytes{area="heap"}
hikaricp_connections_active
```