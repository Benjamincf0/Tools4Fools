import { apiDelete, apiGet, apiPost, apiPut } from '../api'
import { today } from '../utils/dates'

// The rule types the backend accepts, with what each one counts.
export const RULE_TYPES = {
  TOOL_QUANTITY: 'Bulk rental (tools in one rental)',
  TOOLS_RENTED_IN_LAST_MONTH: 'Tools rented in the last 30 days',
  WORKSHOPS_ATTENDED_IN_LAST_YEAR: 'Workshops attended in the last year',
}

export const DISCOUNT_STATUSES = {
  ACTIVE: 'Active',
  SCHEDULED: 'Scheduled',
  ENDED: 'Ended',
}

// A discount applies from its start date up to, but not including, its end date (same rule as the backend).
export function discountStatus(discount, date = today()) {
  if (discount.startDate > date) return 'SCHEDULED'
  return discount.endDate <= date ? 'ENDED' : 'ACTIVE'
}

// e.g. "15%" or "$10.00"
export function formatAmount(discount) {
  return discount.percentageDiscount > 0
    ? `${discount.percentageDiscount}%`
    : `$${discount.fixedDiscount.toFixed(2)}`
}

export function listDiscounts() {
  return apiGet('/discounts')
}

export function getDiscount(discountId) {
  return apiGet(`/discounts/${discountId}`)
}

// body: {percentageDiscount, fixedDiscount, ruleType, threshold, startDate, endDate,
//        combinable, appliesToWorkshop, eligibleToolTypeIds}
export function createDiscount(body) {
  return apiPost('/discounts', body)
}

export function updateDiscount(discountId, body) {
  return apiPut(`/discounts/${discountId}`, body)
}

// The backend deletes a discount nobody has used (204), but only ends one that was already used (200),
// so payments keep their link to it.
export async function deleteDiscount(discountId) {
  const discount = await apiDelete(`/discounts/${discountId}`)
  return discount === null ? { deleted: true } : { deleted: false, discount }
}

// The logged-in customer's progress toward each active loyalty discount:
// [{discountId, ruleType, appliesToWorkshop, eligibleToolTypeIds, threshold, current, remaining, qualified,
//   percentageDiscount, fixedDiscount, endDate}]
export function getMyIncentives() {
  return apiGet('/discounts/my-incentives')
}
