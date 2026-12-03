import http from 'k6/http'
import { check } from 'k6'

const base = __ENV.BASE_URL || 'http://localhost:8081'
const managerUser = __ENV.MANAGER_USER
const managerPassword = __ENV.MANAGER_PASSWORD
const customerPassword = 'LoadTest123'
const vus = Number(__ENV.VUS || 100)

export const options = {
  scenarios: {
    rentals: { executor: 'per-vu-iterations', vus, iterations: 1, maxDuration: '5m' },
  },
  thresholds: {
    'http_req_duration{request:quote}': ['p(95)<2000'],
    'http_req_duration{request:create}': ['p(95)<2000'],
    'http_req_failed{request:quote}': ['rate==0'],
    'http_req_failed{request:create}': ['rate==0'],
    checks: ['rate==1'],
  },
}

function requireStatus(response, expected, action) {
  if (response.status !== expected) {
    throw new Error(`${action}: expected ${expected}, received ${response.status}: ${response.body}`)
  }
}

function post(path, body, csrfToken, requestTag) {
  return http.post(`${base}${path}`, JSON.stringify(body), {
    headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': csrfToken },
    ...(requestTag ? { tags: { request: requestTag } } : {}),
  })
}

function login(username, password) {
  const firstToken = http.get(`${base}/auth/csrf`)
  requireStatus(firstToken, 200, 'Get CSRF token')
  const response = post('/auth/login', { username, password }, firstToken.json().token)
  requireStatus(response, 200, 'Log in')
  const newToken = http.get(`${base}/auth/csrf`)
  requireStatus(newToken, 200, 'Get token after login')
  return newToken.json().token
}

function futureDate(days) {
  const date = new Date()
  date.setUTCDate(date.getUTCDate() + days)
  return date.toISOString().slice(0, 10)
}

export function setup() {
  if (!managerUser || !managerPassword) {
    throw new Error('Set MANAGER_USER and MANAGER_PASSWORD for the disposable load-test database')
  }

  const managerToken = login(managerUser, managerPassword)
  const runId = Date.now()

  const type = post('/tool-types', {
    name: `NFR1 Test Type ${runId}`,
    dailyRate: 10,
    requiresCertification: false,
  }, managerToken)
  requireStatus(type, 201, 'Create test tool type')
  const toolTypeId = type.json().id

  const tool = post('/tools', {
    typeId: toolTypeId,
    serialNumber: `NFR1-${runId}`,
    status: 'IN_CIRCULATION',
    condition: 'GOOD',
  }, managerToken)
  requireStatus(tool, 201, 'Create test tool')

  const users = []
  for (let i = 0; i < vus; i++) {
    const username = `nfr1_${runId}_${i}`
    const account = post('/accounts', {
      username,
      password: customerPassword,
      email: `${username}@example.com`,
    }, managerToken)
    requireStatus(account, 201, `Create customer ${i}`)
    users.push(username)
  }
  return { toolTypeId, users }
}

export default function (data) {
  const token = login(data.users[__VU - 1], customerPassword)
  const date = futureDate(14 + __VU)
  const request = {
    toolTypeId: data.toolTypeId,
    quantity: 1,
    startDate: date,
    endDate: date,
  }

  const quote = post('/rentals/quote', request, token, 'quote')
  const quoteOk = check(quote, { 'quote returns 200': (r) => r.status === 200 })
  if (!quoteOk) return

  const create = post('/rentals', { ...request, paymentToken: 'sim-approved' }, token, 'create')
  check(create, { 'rental returns 201': (r) => r.status === 201 })
}
