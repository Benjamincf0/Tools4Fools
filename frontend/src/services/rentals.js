import { apiGet, apiPost } from '../api'

export const RENTAL_STATUSES = {
  AWAITING_PICKUP: 'Awaiting pickup',
  CHECKED_OUT: 'Checked out',
  RETURNED: 'Returned',
}

// status: 'AWAITING_PICKUP', 'CHECKED_OUT', 'RETURNED', or omitted for both active statuses.
export function listRentals(status) {
  return apiGet(status ? `/rentals?status=${status}` : '/rentals')
}

export function getRental(rentalId) {
  return apiGet(`/rentals/${rentalId}`)
}

// The price of a rental with any discounts, for customers and employees. Nothing is charged or reserved.
// body: {toolTypeId, quantity, startDate, endDate}
// Returns {..., days, dailyRate, originalPrice, amount, discountIds}; amount is the price after discounts.
export function getQuote(body) {
  return apiPost('/rentals/quote', body)
}

// true if the logged-in customer or employee has the certificate this tool type needs, or it needs none.
export function hasRequiredCertificate(toolTypeId) {
  return apiGet(`/rentals/certification?toolTypeId=${toolTypeId}`)
}

// Reserves the tools and charges the customer in one step, so a failed payment rents nothing.
// rental: {toolTypeId, quantity, startDate, endDate}
// Returns {rentalId, paymentId, toolIds, startDate, endDate, originalPrice, amount}; amount is what was charged.
export function createRental({ toolTypeId, quantity, startDate, endDate }) {
  // The same token workshop registration uses; the backend's payment gateway approves it.
  const paymentToken = 'sim-approved'
  return apiPost('/rentals', { toolTypeId, quantity, startDate, endDate, paymentToken })
}

// body: {datePickedUp, tools: [{toolId, condition, notes, needsRepair: false}]}
export function recordCheckout(rentalId, body) {
  return apiPost(`/rentals/${rentalId}/checkout`, body)
}

// body: {dateReturned, tools: [{toolId, condition, notes, needsRepair}]}
export function processReturn(rentalId, body) {
  return apiPost(`/rentals/${rentalId}/return`, body)
}
