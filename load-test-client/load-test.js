import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

// Custom metrics
const registerRate = new Rate('register_success');
const loginRate = new Rate('login_success');
const todoCreateRate = new Rate('todo_create_success');
const todoUpdateRate = new Rate('todo_update_success');
const todoGetRate = new Rate('todo_get_success');

const registerDuration = new Trend('register_duration');
const loginDuration = new Trend('login_duration');
const todoCreateDuration = new Trend('todo_create_duration');
const todoUpdateDuration = new Trend('todo_update_duration');
const todoGetDuration = new Trend('todo_get_duration');

export let options = {
  stages: [
    { duration: '30s', target: 10 },   // Ramp up to 10 users
    { duration: '1m', target: 50 },    // Ramp up to 50 users
    { duration: '2m', target: 100 },   // Ramp up to 100 users
    { duration: '1m', target: 100 },   // Stay at 100 users
    { duration: '30s', target: 0 },    // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'], // 95% of requests should be below 500ms
    http_req_failed: ['rate<0.1'],    // Error rate should be below 10%
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  const userId = __VU; // Virtual user ID
  const username = `testuser${userId}`;
  const password = 'password123';
  const email = `${username}@example.com`;

  // Register user
  const registerPayload = JSON.stringify({
    username: username,
    email: email,
    password: password,
  });

  const registerStart = new Date().getTime();
  const registerResponse = http.post(`${BASE_URL}/api/auth/register`, registerPayload, {
    headers: { 'Content-Type': 'application/json' },
  });
  const registerEnd = new Date().getTime();
  registerDuration.add(registerEnd - registerStart);

  const registerSuccess = check(registerResponse, {
    'register status is 200 or 409 (already exists)': (r) => r.status === 200 || r.status === 409,
  });
  registerRate.add(registerSuccess);

  // Login
  const loginPayload = JSON.stringify({
    username: username,
    password: password,
  });

  const loginStart = new Date().getTime();
  const loginResponse = http.post(`${BASE_URL}/api/auth/login`, loginPayload, {
    headers: { 'Content-Type': 'application/json' },
  });
  const loginEnd = new Date().getTime();
  loginDuration.add(loginEnd - loginStart);

  const loginSuccess = check(loginResponse, {
    'login status is 200': (r) => r.status === 200,
  });
  loginRate.add(loginSuccess);

  if (!loginSuccess) {
    console.log(`Login failed for user ${userId}: ${loginResponse.status} ${loginResponse.body}`);
    return;
  }

  const loginData = JSON.parse(loginResponse.body);
  const token = loginData.token;

  const headers = {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${token}`,
  };

  // Create todo
  const createPayload = JSON.stringify({
    title: `Todo for user ${userId}`,
    description: `Description for user ${userId}`,
    completed: false,
  });

  const createStart = new Date().getTime();
  const createResponse = http.post(`${BASE_URL}/api/todos`, createPayload, { headers });
  const createEnd = new Date().getTime();
  todoCreateDuration.add(createEnd - createStart);

  const createSuccess = check(createResponse, {
    'create todo status is 200': (r) => r.status === 200,
  });
  todoCreateRate.add(createSuccess);

  if (createSuccess) {
    const todo = JSON.parse(createResponse.body);
    const todoId = todo.id;

    // Update todo
    const updatePayload = JSON.stringify({
      title: `Updated Todo for user ${userId}`,
      description: `Updated Description for user ${userId}`,
      completed: true,
    });

    const updateStart = new Date().getTime();
    const updateResponse = http.put(`${BASE_URL}/api/todos/${todoId}`, updatePayload, { headers });
    const updateEnd = new Date().getTime();
    todoUpdateDuration.add(updateEnd - updateStart);

    const updateSuccess = check(updateResponse, {
      'update todo status is 200': (r) => r.status === 200,
    });
    todoUpdateRate.add(updateSuccess);

    // Get todos
    const getStart = new Date().getTime();
    const getResponse = http.get(`${BASE_URL}/api/todos`, { headers });
    const getEnd = new Date().getTime();
    todoGetDuration.add(getEnd - getStart);

    const getSuccess = check(getResponse, {
      'get todos status is 200': (r) => r.status === 200,
    });
    todoGetRate.add(getSuccess);
  }

  // Random sleep to simulate user think time
  sleep(Math.random() * 2 + 1); // 1-3 seconds
}

export function handleSummary(data) {
  return {
    'stdout': textSummary(data, { indent: ' ', enableColors: true }),
    'load-test-report.json': JSON.stringify(data),
  };
}