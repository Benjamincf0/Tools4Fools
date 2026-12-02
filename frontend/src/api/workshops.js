import { apiFetch, apiSend, readJson } from '../api.js'

// Upcoming, non-cancelled workshops.
export async function getWorkshops() {
  return readJson(await apiFetch('/workshops'))
}

export async function getWorkshop(id) {
  return readJson(await apiFetch(`/workshops/${id}`))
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
