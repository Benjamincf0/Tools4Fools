import { apiGet, apiPost } from '../api'

export const RENTAL_STATUSES = {
  AWAITING_PICKUP: 'Awaiting pickup',
  CHECKED_OUT: 'Checked out',
  RETURNED: 'Returned',
}

export const TOOL_CONDITIONS = ['NEW', 'GOOD', 'FAIR', 'POOR', 'DAMAGED']

// status: 'AWAITING_PICKUP', 'CHECKED_OUT', 'RETURNED', or omitted for both active statuses.
export function listRentals(status) {
  return apiGet(status ? `/rentals?status=${status}` : '/rentals')
}

export function getRental(rentalId) {
  return apiGet(`/rentals/${rentalId}`)
}

// body: {datePickedUp, tools: [{toolId, condition, notes}]}
export function recordCheckout(rentalId, body) {
  return apiPost(`/rentals/${rentalId}/checkout`, body)
}

// body: {dateReturned, tools: [{toolId, condition, notes, needsRepair}]}
export function processReturn(rentalId, body) {
  return apiPost(`/rentals/${rentalId}/return`, body)
}
