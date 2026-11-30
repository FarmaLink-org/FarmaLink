
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  vus: 5,
  duration: '30s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500']
  }
};

const identityUrl = 'http://host.docker.internal:8081';
const organizationUrl = 'http://host.docker.internal:8082';

export default function () {
  const identityResponse = http.get(
    `${identityUrl}/api/v1/identity/health`
  );

  check(identityResponse, {
    'Identity responde HTTP 200': (response) => response.status === 200
  });

  const organizationResponse = http.get(
    `${organizationUrl}/api/v1/organizations/health`
  );

  check(organizationResponse, {
    'Organization responde HTTP 200': (response) => response.status === 200
  });

  sleep(1);
}
