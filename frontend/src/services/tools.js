import { apiGet, apiPost } from '../api'

export const TOOL_STATUSES = {
  IN_CIRCULATION: 'In circulation',
  AWAITING_INSPECTION: 'Awaiting inspection',
  UNDER_REPAIR: 'Under repair',
  REMOVED: 'Removed',
}

export const TOOL_CONDITIONS = ['NEW', 'GOOD', 'FAIR', 'POOR', 'DAMAGED']

// Must match the backend's ToolCategory enum. Listed in display order.
export const TOOL_CATEGORIES = {
  HAND_TOOLS: 'Hand Tools',
  POWER_TOOLS: 'Power Tools',
  LAWN_AND_GARDEN: 'Lawn and Garden',
  PLUMBING: 'Plumbing',
  ELECTRICAL: 'Electrical',
  LADDERS_AND_SCAFFOLDING: 'Ladders and Scaffolding',
  OTHER: 'Other',
}

// Shown for a tool type with no uploaded image (imageName is null); the file is public/images/default.png.
export const DEFAULT_IMAGE_NAME = 'default.png'

// Statuses a tool can be verified from: back from a rental, or sent to repair.
export const INSPECTION_STATUSES = ['AWAITING_INSPECTION', 'UNDER_REPAIR']

// e.g. 'DAMAGED' -> 'Damaged'
export function formatCondition(condition) {
  return condition ? condition.charAt(0) + condition.slice(1).toLowerCase() : '—'
}

export function listToolsForInspection() {
  return apiGet(`/tools?${INSPECTION_STATUSES.map((status) => `status=${status}`).join('&')}`)
}

// Categories appear in URLs in lowercase, e.g. POWER_TOOLS is /tools/power_tools, matching the
// image names in public/images/categories.
export function categorySlug(category) {
  return category.toLowerCase()
}

// The category for a URL segment, or null if there is no such category.
export function categoryFromSlug(slug) {
  const category = String(slug).toUpperCase()
  return category in TOOL_CATEGORIES ? category : null
}

export function categoryImageUrl(category) {
  return `/images/categories/${categorySlug(category)}.png`
}

export function getToolTypes() {
  return apiGet('/tool-types')
}

export function getToolType(toolTypeId) {
  return apiGet(`/tool-types/${toolTypeId}`)
}

// true if this many tools of the type can be rented for the whole period. Dates are yyyy-MM-dd.
export function isToolTypeAvailable(toolTypeId, startDate, endDate, quantity = 1) {
  const query = new URLSearchParams({ startDate, endDate, quantity })
  return apiGet(`/tool-types/${toolTypeId}/availability?${query}`)
}

// The uploaded image, or the default one when the tool type has none (imageName is null).
export function toolTypeImageUrl(toolType) {
  return toolType.imageName ? `/api/tool-types/${toolType.id}/image` : '/images/default.png'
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
