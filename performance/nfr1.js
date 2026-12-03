import http from 'k6/http'
import { check, sleep } from 'k6'

const base = __ENV.BASE_URL || 'http://localhost:8080'
const date = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10)

export const options = {
  vus: 100,
  duration: '2m',
  thresholds: {
    'http_req_duration{request:catalog}': ['p(95)<2000'],
    'http_req_duration{request:availability}': ['p(95)<2000'],
    checks: ['rate==1'],
  },
}

export default function () {
  const catalog = http.get(`${base}/tool-types`, {
    tags: { request: 'catalog' },
  })

  const catalogWorks = check(catalog, {
    'catalog returns tool types': (r) => r.status === 200 && r.json().length > 0,
  })
  if (!catalogWorks) return

  const id = catalog.json()[0].id
  const availability = http.get(
    `${base}/tool-types/${id}/availability?startDate=${date}&endDate=${date}`,
    { tags: { request: 'availability' } },
  )
  check(availability, {
    'availability returns 200': (r) => r.status === 200,
  })

  sleep(1)
}