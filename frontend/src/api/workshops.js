import { apiFetch, apiSend, readJson } from '../api.js'

// The backend sends dates as timestamps of local midnight (e.g. 2026-12-10T05:00:00.000Z);
// this turns them back into the local YYYY-MM-DD date used by date inputs.
function dateOnly(timestamp) {
  const d = new Date(timestamp)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

// Upcoming, non-cancelled workshops.
export async function getWorkshops() {
  const workshops = await readJson(await apiFetch('/workshops'))
  return workshops.map((w) => ({
    ...w,
    startDate: dateOnly(w.startDate),
    endDate: dateOnly(w.endDate),
  }))
}

// workshop: { startDate, endDate, startTime, endTime, capacity, price, teacherId, toolTypeId }
export async function createWorkshop(workshop) {
  return readJson(await apiSend('/workshops', 'POST', workshop))
}

export async function updateWorkshop(id, workshop) {
  return readJson(await apiSend(`/workshops/${id}`, 'PUT', workshop))
}

export async function cancelWorkshop(id) {
  return readJson(await apiSend(`/workshops/${id}/cancellation`, 'POST'))
}

export async function deleteWorkshop(id) {
  return readJson(await apiSend(`/workshops/${id}`, 'DELETE'))
}

// Employees available as instructors: [{ id, username }], where id is the teacherId.
export async function getEmployees() {
  return readJson(await apiFetch('/accounts/employees'))
}
