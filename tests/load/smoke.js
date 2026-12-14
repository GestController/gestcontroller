import http from 'k6/http';
import { check, sleep } from 'k6';

/**
 * Smoke load test for PR quality gate.
 * Hits local health endpoints only — never AWS QA/PROD.
 */
export const options = {
  vus: 1,
  duration: '10s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

const identityBase = __ENV.IDENTITY_BASE_URL || 'http://127.0.0.1:8081';
const policyBase = __ENV.POLICY_BASE_URL || 'http://127.0.0.1:8082';
const controlBase = __ENV.CONTROL_BASE_URL || 'http://127.0.0.1:8083';
const eventBase = __ENV.EVENT_BASE_URL || 'http://127.0.0.1:8084';

export default function () {
  const identity = http.get(`${identityBase}/api/identities/health`);
  check(identity, {
    'identity health is 200': (r) => r.status === 200,
    'identity status is UP': (r) => r.json('status') === 'UP',
  });

  const policy = http.get(`${policyBase}/api/policies/health`);
  check(policy, {
    'policy health is 200': (r) => r.status === 200,
    'policy status is UP': (r) => r.json('status') === 'UP',
  });

  const control = http.get(`${controlBase}/api/access/health`);
  check(control, {
    'control health is 200': (r) => r.status === 200,
    'control status is UP': (r) => r.json('status') === 'UP',
  });

  const events = http.get(`${eventBase}/api/events/health`);
  check(events, {
    'events health is 200': (r) => r.status === 200,
    'events status is UP': (r) => r.json('status') === 'UP',
  });

  sleep(1);
}
