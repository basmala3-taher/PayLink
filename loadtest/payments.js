// k6 load test for the Phase 2 target: 100 payments per second for 60 seconds.
//
//   docker compose up -d --build
//   k6 run -e STAFF_API_KEY=local-staff-key loadtest/payments.js
//
// Needs k6 (https://k6.io). The test creates CUSTOMERS accounts first (setup, not measured),
// tops each one up, then pays 10 EGP to ElectroCo at a constant 100 requests/second.
// 6000 payments over 2000 accounts = 3 per account, which stays under the velocity rule
// (5 payments / 60 s) and the 5,000 EGP basic daily limit, so a rejection is a real failure.
import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const CUSTOMERS = parseInt(__ENV.CUSTOMERS || '2000');
const RATE = parseInt(__ENV.RATE || '100');          // payments per second
const DURATION = __ENV.DURATION || '60s';
const JSON_HEADERS = { 'Content-Type': 'application/json' };

export const options = {
  setupTimeout: '15m',
  scenarios: {
    pay: {
      executor: 'constant-arrival-rate',
      rate: RATE,
      timeUnit: '1s',
      duration: DURATION,
      preAllocatedVUs: Math.max(20, RATE * 2),
      maxVUs: Math.max(100, RATE * 8),
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{name:pay}': ['p(95)<1000', 'p(99)<2000'],
    checks: ['rate>0.99'],
    dropped_iterations: ['count==0'], // PayLink could not keep up with 100/s
  },
};

function field(row, name) {
  const key = Object.keys(row).find((k) => k.toLowerCase() === name.toLowerCase());
  return row[key];
}

export function setup() {
  const billers = http.get(`${BASE}/api/billers`).json();
  const electro = billers.find((b) => String(field(b, 'Name')).toUpperCase() === 'ELECTROCO');
  const services = http.get(`${BASE}/api/billers/${field(electro, 'BillerID')}/services`).json();
  const serviceId = field(services[0], 'ServiceID');

  const run = Date.now() % 100000000; // keeps phone numbers unique between runs
  const ids = [];
  for (let start = 0; start < CUSTOMERS; start += 50) {
    const batch = [];
    for (let i = start; i < Math.min(start + 50, CUSTOMERS); i++) {
      batch.push(['POST', `${BASE}/api/accounts`,
        JSON.stringify({ name: `Load ${i}`, phone: `+20${run}${String(i).padStart(4, '0')}`.slice(0, 15), email: null }),
        { headers: JSON_HEADERS }]);
    }
    const responses = http.batch(batch);
    const topUps = [];
    for (const r of responses) {
      const id = r.json('id');
      ids.push(id);
      topUps.push(['POST', `${BASE}/api/wallets/${id}/top-ups`,
        JSON.stringify({ amount: 1000, reference: `LOADTOP-${run}-${id}` }), { headers: JSON_HEADERS }]);
    }
    http.batch(topUps);
  }
  return { ids, serviceId };
}

export default function (data) {
  const customerId = data.ids[(__ITER * 7919 + __VU) % data.ids.length];
  const res = http.post(`${BASE}/api/v1/payments`, JSON.stringify({
    customerId,
    serviceId: data.serviceId,
    channel: 'APP',
    billerCode: 'ELECTROCO',
    serviceCode: 'ELECTRICITY',
    amount: 10.0,
  }), {
    headers: Object.assign({ 'Idempotency-Key': `load-${__VU}-${__ITER}-${Date.now()}` }, JSON_HEADERS),
    tags: { name: 'pay' },
  });
  check(res, {
    'accepted (202)': (r) => r.status === 202,
    'payment completed': (r) => r.json('status') === 'Completed',
  });
}