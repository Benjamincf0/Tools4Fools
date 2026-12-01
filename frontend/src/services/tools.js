import { apiGet, apiPost } from '../api'

export const TOOL_STATUSES = {
  IN_CIRCULATION: 'In circulation',
  AWAITING_INSPECTION: 'Awaiting inspection',
  UNDER_REPAIR: 'Under repair',
  REMOVED: 'Removed',
}

export const TOOL_CONDITIONS = ['NEW', 'GOOD', 'FAIR', 'POOR', 'DAMAGED']

// Statuses a tool can be verified from: back from a rental, or sent to repair.
export const INSPECTION_STATUSES = ['AWAITING_INSPECTION', 'UNDER_REPAIR']

// e.g. 'DAMAGED' -> 'Damaged'
export function formatCondition(condition) {
  return condition ? condition.charAt(0) + condition.slice(1).toLowerCase() : '—'
}

export function listToolsForInspection() {
  return apiGet(`/tools?${INSPECTION_STATUSES.map((status) => `status=${status}`).join('&')}`)
}

export function getTool(toolId) {
  return apiGet(`/tools/${toolId}`)
}

// Newest first, each with the authorUsername of the employee who recorded it.
export function getToolNotes(toolId) {
  return apiGet(`/tools/${toolId}/notes`)
}

// body: {condition, passed, notes}
export function verifyTool(toolId, body) {
  return apiPost(`/tools/${toolId}/verification`, body)
}
