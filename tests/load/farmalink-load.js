import http from 'k6/http';
import { check, group, sleep } from 'k6';

// URLs parametrizables: en CI son localhost; en local con Docker puedes usar
//   k6 run -e HOST=host.docker.internal tests/load/farmalink-load.js
const HOST = __ENV.HOST || 'localhost';
const services = {
  identity: __ENV.IDENTITY_URL || `http://${HOST}:8081`,
  organization: __ENV.ORGANIZATION_URL || `http://${HOST}:8082`,
  workforce: __ENV.WORKFORCE_URL || `http://${HOST}:8083`,
  consumption: __ENV.CONSUMPTION_URL || `http://${HOST}:8084`
};

export const options = {
  stages: [
    { duration: '10s', target: 10 },
    { duration: '30s', target: 10 },
    { duration: '5s', target: 0 }
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
    checks: ['rate>0.99']
  }
};

export default function () {
  // /actuator/health es público en los 4 servicios (los /api/v1/**/health exigen JWT).
  for (const [name, baseUrl] of Object.entries(services)) {
    group(name, () => {
      const res = http.get(`${baseUrl}/actuator/health/liveness`);
      check(res, {
        [`${name} health responde 200`]: (r) => r.status === 200,
        [`${name} health status UP`]: (r) => r.json('status') === 'UP'
      });
    });
  }

  // Endpoint público de Identity (JWKS) bajo carga: valida firma/claves disponibles.
  const jwks = http.get(`${services.identity}/.well-known/jwks.json`);
  check(jwks, {
    'identity JWKS responde 200': (r) => r.status === 200,
    'identity JWKS contiene claves': (r) => (r.json('keys') || []).length > 0
  });

  // Endpoint protegido sin token: debe rechazar (401) y no caerse bajo carga.
  const unauth = http.get(`${services.workforce}/api/v1/workforce/employees`, {
    responseCallback: http.expectedStatuses(401)
  });
  check(unauth, { 'workforce protegido responde 401 sin token': (r) => r.status === 401 });
}

export function handleSummary(data) {
  return { 'k6-summary.json': JSON.stringify(data, null, 2) };
}
