// Seeds an empty, local demo database through the same API used by the frontend.
// Start the backend with demo_manager bootstrapped before running this script.
const base = process.env.DEMO_API_BASE ?? 'http://127.0.0.1:8080'
const endpoint = new URL(base)
if (endpoint.protocol !== 'http:' || !['127.0.0.1', 'localhost', '[::1]'].includes(endpoint.hostname) || endpoint.pathname !== '/' || endpoint.search || endpoint.hash) {
  throw new Error('DEMO_API_BASE must be a local HTTP origin.')
}
const password = 'DemoPass321!'

class Session {
  cookie = ''

  async request(path, method = 'GET', body) {
    const headers = {}
    if (this.cookie) headers.Cookie = this.cookie
    if (method !== 'GET') {
      const csrf = await this.request('/auth/csrf')
      headers.Cookie = this.cookie
      headers[csrf.headerName] = csrf.token
      headers['Content-Type'] = 'application/json'
    }
    const response = await fetch(base + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
    const cookie = response.headers.get('set-cookie')
    if (cookie) this.cookie = cookie.split(';')[0]
    const data = response.status === 204 ? null : await response.json()
    if (!response.ok) throw new Error(`${method} ${path}: ${response.status} ${JSON.stringify(data)}`)
    return data
  }
}

function day(offset) {
  const parts = new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Toronto', year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date())
  const values = Object.fromEntries(parts.map(({ type, value }) => [type, value]))
  const date = new Date(Date.UTC(+values.year, +values.month - 1, +values.day + offset))
  return date.toISOString().slice(0, 10)
}

async function main() {
  const manager = new Session()
  const loggedIn = await manager.request('/auth/login', 'POST', { username: 'demo_manager', password })
  if (!loggedIn.roles.includes('Manager')) throw new Error('demo_manager is not a manager.')
  const types = await manager.request('/tool-types')
  const employees = await manager.request('/accounts/employees')
  if (types.length || employees.length) throw new Error('This seed requires a fresh demo database with no tools or employees. See demo/README.md.')

  const employee = await manager.request('/accounts/employees', 'POST', { username: 'demo_employee', email: 'employee@example.com', password })
  const instructor = (await manager.request('/accounts/employees')).find((item) => item.username === employee.username)
  if (!instructor) throw new Error('The created employee was not found as an instructor.')
  const type = await manager.request('/tool-types', 'POST', { name: 'Cordless drill', dailyRate: 20, requiresCertification: false, category: 'POWER_TOOLS', description: 'A cordless drill for home projects.' })
  for (const serialNumber of ['DEMO-DRILL-001', 'DEMO-DRILL-002', 'DEMO-DRILL-003', 'DEMO-DRILL-004']) {
    await manager.request('/tools', 'POST', { typeId: type.id, serialNumber, status: 'IN_CIRCULATION', condition: 'GOOD' })
  }
  const workshopDate = day(4)
  const workshop = await manager.request('/workshops', 'POST', { startDate: workshopDate, endDate: workshopDate, startTime: '10:00', endTime: '11:00', capacity: 10, price: 25, teacherId: instructor.id, toolTypeId: type.id })
  await manager.request('/discounts', 'POST', { percentageDiscount: 10, fixedDiscount: 0, ruleType: 'TOOL_QUANTITY', threshold: 2, startDate: day(0), endDate: day(30), combinable: false, appliesToWorkshop: false, eligibleToolTypeIds: [type.id] })

  const customer = new Session()
  await customer.request('/accounts', 'POST', { username: 'demo_customer', email: 'customer@example.com', password })
  await customer.request('/auth/login', 'POST', { username: 'demo_customer', password })
  const rental = await customer.request('/rentals', 'POST', { toolTypeId: type.id, quantity: 1, startDate: day(0), endDate: day(1), paymentToken: 'sim-approved' })
  const employeeSession = new Session()
  await employeeSession.request('/auth/login', 'POST', { username: 'demo_employee', password })
  await employeeSession.request(`/rentals/${rental.rentalId}/checkout`, 'POST', { datePickedUp: day(0), tools: rental.toolIds.map((toolId) => ({ toolId, condition: 'GOOD', notes: '', needsRepair: false })) })
  const pendingRental = await customer.request('/rentals', 'POST', { toolTypeId: type.id, quantity: 1, startDate: day(0), endDate: day(1), paymentToken: 'sim-approved' })
  const canReview = await customer.request(`/tool-types/${type.id}/reviews/mine`)
  if (!canReview.canReview) throw new Error(`The demo customer cannot review the seeded tool: ${canReview.reason}`)

  console.log(`Demo ready: workshop #${workshop.id} on ${workshopDate}; rental #${rental.rentalId} is picked up and the customer can review the tool; rental #${pendingRental.rentalId} is ready for employee pickup.`)
  console.log('Accounts: demo_manager, demo_customer, demo_employee')
  console.log(`Password: ${password}`)
}

main().catch((error) => { console.error(`Demo setup stopped: ${error.message}`); process.exitCode = 1 })
