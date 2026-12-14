import http from 'k6/http';
import { check, sleep } from 'k6';

/**
 * Sustained load scenario — run manually / scheduled against QA only.
 * Do not wire this into every PR; it burns AWS Academy credits.
 */
export const options = {
  stages: [
    { duration: '1m', target: 10 },
    { duration: '3m', target: 10 },
    { duration: '1m', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

const identityBase = __ENV.IDENTITY_BASE_URL || 'http://127.0.0.1:8081';
const policyBase = __ENV.POLICY_BASE_URL || 'http://127.0.0.1:8082';

export default function () {
  const identity = http.get(`${identityBase}/api/identities/health`);
  check(identity, {
    'identity health is 200': (r) => r.status === 200,
  });

  const policy = http.get(`${policyBase}/api/policies/health`);
  check(policy, {
    'policy health is 200': (r) => r.status === 200,
  });

  sleep(0.5);
}
