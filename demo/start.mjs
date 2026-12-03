// One-command local demo. Every run creates a fresh, separate PostgreSQL database.
import { spawn } from 'node:child_process'
import { createHash, randomBytes } from 'node:crypto'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import net from 'node:net'
import { userInfo } from 'node:os'
import { fileURLToPath } from 'node:url'
import path from 'node:path'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const frontend = path.join(root, 'frontend')
const dbName = `ecse321_demo_${randomBytes(6).toString('hex')}`
const pgHost = process.env.PGHOST || 'localhost'
const pgPort = process.env.PGPORT || '5432'
let pgUser = process.env.PGUSER || 'postgres'
const pgPassword = process.env.PGPASSWORD || '123456'
const children = new Set()
let stopping = false

function launch(command, args, options = {}) {
  const child = spawn(command, args, {
    cwd: root, env: process.env, stdio: 'inherit',
    // Windows needs a shell for npm.cmd and gradlew.bat, but not for Node or createdb.exe.
    shell: process.platform === 'win32' && ['npm', 'gradlew.bat'].includes(command),
    detached: process.platform !== 'win32', ...options,
  })
  children.add(child)
  child.once('exit', () => children.delete(child))
  return child
}

function finished(child, description) {
  return new Promise((resolve, reject) => {
    child.once('error', (error) => reject(new Error(`${description}: ${error.message}`)))
    child.once('exit', (code, signal) => code === 0 ? resolve() : reject(new Error(`${description} failed (${signal || code}).`)))
  })
}

async function freePort(start) {
  for (let port = start; port < start + 100; port++) {
    const available = await new Promise((resolve) => {
      const server = net.createServer()
      server.once('error', () => resolve(false))
      server.listen(port, '127.0.0.1', () => server.close(() => resolve(true)))
    })
    if (available) return port
  }
  throw new Error(`No free localhost port near ${start}.`)
}

async function waitForBackend(base, backend) {
  let exited = false
  backend.once('exit', () => { exited = true })
  backend.once('error', () => { exited = true })
  for (let attempt = 0; attempt < 180; attempt++) {
    if (exited) throw new Error('Backend exited before it was ready. Check the output above.')
    try {
      const response = await fetch(`${base}/auth/csrf`, { signal: AbortSignal.timeout(1500) })
      if (response.ok) {
        const csrf = await response.json()
        const login = await fetch(`${base}/auth/login`, {
          method: 'POST', signal: AbortSignal.timeout(1500),
          headers: { 'Content-Type': 'application/json', Cookie: response.headers.get('set-cookie')?.split(';')[0] || '', [csrf.headerName]: csrf.token },
          body: JSON.stringify({ username: 'demo_manager', password: 'DemoPass321!' }),
        })
        if (login.ok) return
      }
    } catch { /* The backend is still starting. */ }
    await new Promise((resolve) => setTimeout(resolve, 1000))
  }
  throw new Error('Backend did not start within three minutes. Check Java 27 and PostgreSQL.')
}

async function waitForFrontend(base, vite) {
  let exited = false
  vite.once('exit', () => { exited = true })
  vite.once('error', () => { exited = true })
  for (let attempt = 0; attempt < 60; attempt++) {
    if (exited) throw new Error('Frontend exited before it was ready. Check the output above.')
    try {
      if ((await fetch(base, { signal: AbortSignal.timeout(1500) })).ok) return
    } catch { /* Vite is still starting. */ }
    await new Promise((resolve) => setTimeout(resolve, 1000))
  }
  throw new Error('Frontend did not start within one minute.')
}

function stop() {
  if (stopping) return
  stopping = true
  for (const child of children) {
    if (!child.pid) continue
    try {
      if (process.platform === 'win32') spawn('taskkill', ['/pid', String(child.pid), '/T', '/F'], { stdio: 'ignore' })
      else process.kill(-child.pid, 'SIGTERM')
    } catch { /* The process already exited. */ }
  }
}

function openTab(url) {
  const candidates = []
  if (process.platform === 'darwin') {
    candidates.push(['open', ['-a', 'Google Chrome', url]])
  } else if (process.platform === 'win32') {
    const chrome = [
      process.env.PROGRAMFILES && path.join(process.env.PROGRAMFILES, 'Google', 'Chrome', 'Application', 'chrome.exe'),
      process.env['PROGRAMFILES(X86)'] && path.join(process.env['PROGRAMFILES(X86)'], 'Google', 'Chrome', 'Application', 'chrome.exe'),
      process.env.LOCALAPPDATA && path.join(process.env.LOCALAPPDATA, 'Google', 'Chrome', 'Application', 'chrome.exe'),
    ].find((candidate) => candidate && existsSync(candidate))
    if (chrome) candidates.push([chrome, [url]])
    candidates.push(['cmd.exe', ['/c', 'start', '', 'chrome.exe', url]])
  } else {
    candidates.push(...['google-chrome', 'google-chrome-stable', 'chromium', 'chromium-browser'].map((command) => [command, [url]]))
  }

  let index = 0
  const tryNext = () => {
    const [command, args] = candidates[index++] || []
    if (!command) {
      console.error(`Could not open Google Chrome for ${url}; open the printed link in Chrome manually.`)
      return
    }
    const child = spawn(command, args, { stdio: 'ignore', detached: true, windowsHide: true })
    let handled = false
    const failed = () => {
      if (handled) return
      handled = true
      tryNext()
    }
    child.once('error', failed)
    child.once('close', (code) => { if (code !== 0) failed() })
    child.unref()
  }
  tryNext()
}

async function main() {
  if (!['localhost', '127.0.0.1', '::1'].includes(pgHost) || !/^\d+$/.test(pgPort) || +pgPort < 1 || +pgPort > 65535) {
    throw new Error('The demo requires a local PostgreSQL host and a valid port.')
  }
  console.log('Creating a fresh local demo database…')
  const pgEnv = { ...process.env, PGHOST: pgHost, PGPORT: pgPort, PGUSER: pgUser, PGPASSWORD: pgPassword, PGCONNECT_TIMEOUT: '5' }
  try {
    await finished(launch('createdb', [dbName], { env: pgEnv }), 'Creating the demo database')
  } catch (error) {
    const localUser = userInfo().username
    if (process.env.PGUSER || localUser === pgUser) throw error
    console.log(`The default PostgreSQL account could not create a database; trying local account ${localUser}…`)
    pgUser = localUser
    pgEnv.PGUSER = pgUser
    await finished(launch('createdb', [dbName], { env: pgEnv }), 'Creating the demo database (check PostgreSQL and PGUSER/PGPASSWORD)')
  }
  console.log(`Demo database: ${dbName}`)

  const marker = path.join(frontend, 'node_modules', '.demo-lock-sha256')
  const lockHash = createHash('sha256').update(readFileSync(path.join(frontend, 'package-lock.json'))).digest('hex')
  if (!existsSync(marker) || readFileSync(marker, 'utf8') !== lockHash || !existsSync(path.join(frontend, 'node_modules', '.bin', process.platform === 'win32' ? 'vite.cmd' : 'vite'))) {
    console.log('Installing frontend dependencies…')
    await finished(launch('npm', ['ci'], { cwd: frontend }), 'Installing frontend dependencies')
    writeFileSync(marker, lockHash)
  }

  const backendPort = await freePort(8080)
  const frontendPort = await freePort(5173)
  const base = `http://127.0.0.1:${backendPort}`
  const backendEnv = {
    ...process.env,
    SPRING_DATASOURCE_URL: `jdbc:postgresql://${pgHost === '::1' ? '[::1]' : pgHost}:${pgPort}/${dbName}`,
    SPRING_DATASOURCE_USERNAME: pgUser,
    SPRING_DATASOURCE_PASSWORD: pgPassword,
    HARDWARESTORE_BOOTSTRAP_MANAGER_USERNAME: 'demo_manager',
    HARDWARESTORE_BOOTSTRAP_MANAGER_PASSWORD: 'DemoPass321!',
    HARDWARESTORE_BOOTSTRAP_MANAGER_EMAIL: 'manager@example.com',
    SERVER_ADDRESS: '127.0.0.1',
    SERVER_PORT: String(backendPort),
    SERVER_SERVLET_SESSION_COOKIE_NAME: `DEMO_${dbName}`,
  }
  console.log('Starting backend…')
  const backend = launch(process.platform === 'win32' ? 'gradlew.bat' : './gradlew',
    ['--no-daemon', 'bootRun'], { env: backendEnv })
  backend.on('error', (error) => console.error(`Backend could not start: ${error.message}`))
  await waitForBackend(base, backend)
  console.log('Preparing demo accounts and data…')
  await finished(launch(process.execPath, ['demo/seed.mjs'], { env: { ...process.env, DEMO_API_BASE: base } }), 'Seeding demo data')

  console.log('Starting frontend…')
  const viteEnv = { ...process.env, DEMO_BACKEND_URL: base, VITE_DEMO_RUN_ID: dbName }
  const vite = launch('npm', ['run', 'dev', '--', '--host', '127.0.0.1', '--port', String(frontendPort), '--strictPort'], { cwd: frontend, env: viteEnv })
  vite.once('exit', (code) => { if (!stopping) { console.error(`Frontend stopped (${code}).`); stop(); process.exitCode = 1 } })
  backend.once('exit', (code) => { if (!stopping) { console.error(`Backend stopped (${code}).`); stop(); process.exitCode = 1 } })
  await waitForFrontend(`http://127.0.0.1:${frontendPort}/`, vite)
  // Cookies are host-scoped, not port-scoped. Separate loopback hostnames keep the two accounts independent.
  const managerUrl = `http://127.0.0.1:${frontendPort}/__demo/manager`
  const employeeUrl = `http://localhost.:${frontendPort}/__demo/employee`
  const customerUrl = `http://localhost:${frontendPort}/__demo/customer`
  console.log(`\nYaroslav — manager / discounts: ${managerUrl}`)
  console.log(`Employee / rentals: ${employeeUrl}`)
  console.log(`Hamza — customer / reviews: ${customerUrl}`)
  if (process.env.DEMO_SKIP_BROWSER !== '1') {
    openTab(managerUrl)
    openTab(employeeUrl)
    openTab(customerUrl)
  }
  console.log('Logins: demo_manager, demo_customer, demo_employee — password DemoPass321!')
  console.log('Keep this terminal open. Press Ctrl+C to stop the servers.')
}

process.on('SIGINT', () => { stop(); process.exitCode = 0 })
process.on('SIGTERM', () => { stop(); process.exitCode = 0 })
main().catch((error) => { console.error(`Demo could not start: ${error.message}`); stop(); process.exitCode = 1 })
