// Shared k6 helpers. Configure with environment variables; nothing is hard-coded.
// Required: EMAIL, PASSWORD, TEAM_ID, SERVICE_ID. Optional: BASE_URL (default http://localhost:8080).
import http from 'k6/http';
import { check, fail } from 'k6';
export const BASE = (__ENV.BASE_URL || 'http://localhost:8080') + '/api/v1';
export const json = { 'Content-Type': 'application/json' };
export function login() {
  const res = http.post(`${BASE}/auth/login`, JSON.stringify({ email: __ENV.EMAIL, password: __ENV.PASSWORD }), { headers: json, tags: { name: 'login' } });
  if (!check(res, { 'login 200': r => r.status === 200 })) fail('login failed: ' + res.status);
  return res.json('accessToken');
}
export const auth = token => ({ headers: { ...json, Authorization: `Bearer ${token}` } });
// Thresholds make a failing run exit non-zero. They are targets to adjust, not measured results.
export const thresholds = { http_req_failed: ['rate<0.01'], http_req_duration: ['p(95)<800'] };
