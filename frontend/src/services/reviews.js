import { apiDelete, apiGet, apiPut } from '../api'

// Public: {averageRating, count, reviews: [{id, rating, comment, date, authorUsername}]}, newest first.
export function getReviews(toolTypeId) {
  return apiGet(`/tool-types/${toolTypeId}/reviews`)
}

// Signed in only: {canReview, reason, review}. reason says why canReview is false.
export function getMyReview(toolTypeId) {
  return apiGet(`/tool-types/${toolTypeId}/reviews/mine`)
}

// Creates the customer's review, or updates it if they already have one.
export function saveMyReview(toolTypeId, { rating, comment }) {
  return apiPut(`/tool-types/${toolTypeId}/reviews/mine`, { rating, comment })
}

export function deleteMyReview(toolTypeId) {
  return apiDelete(`/tool-types/${toolTypeId}/reviews/mine`)
}
