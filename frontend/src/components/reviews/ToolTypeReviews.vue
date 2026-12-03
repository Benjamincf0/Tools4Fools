<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import ErrorMessage from '../common/ErrorMessage.vue'
import StarRating from './StarRating.vue'
import { deleteMyReview, getMyReview, getReviews, saveMyReview } from '../../services/reviews'
import { useAuthStore } from '../../stores/auth'
import { formatDate } from '../../utils/dates'

const MAX_COMMENT_LENGTH = 1000

const props = defineProps({
  toolTypeId: { type: Number, required: true },
})

const auth = useAuthStore()
const route = useRoute()

const summary = ref(null)
const errors = ref([])
// {canReview, reason, review} for the signed-in account, null when signed out or not loaded yet.
const mine = ref(null)
const rating = ref(null)
const comment = ref('')
const saving = ref(false)
const formErrors = ref([])
const message = ref('')

const canReview = computed(() => mine.value?.canReview === true)
const hasReview = computed(() => Boolean(mine.value?.review))
const reviewCount = computed(() => {
  const count = summary.value?.count ?? 0
  return `${count} review${count === 1 ? '' : 's'}`
})

async function loadReviews() {
  try {
    summary.value = await getReviews(props.toolTypeId)
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  }
}

async function loadMine() {
  mine.value = null
  if (!auth.account) return
  try {
    mine.value = await getMyReview(props.toolTypeId)
    rating.value = mine.value.review?.rating ?? null
    comment.value = mine.value.review?.comment ?? ''
  } catch (error) {
    formErrors.value = error.messages ?? [error.message]
  }
}

async function submit() {
  message.value = ''
  formErrors.value = rating.value ? [] : ['Choose a rating from 1 to 5 stars.']
  if (formErrors.value.length) return

  saving.value = true
  try {
    const review = await saveMyReview(props.toolTypeId, {
      rating: rating.value,
      comment: comment.value,
    })
    message.value = hasReview.value ? 'Your review was updated.' : 'Thanks! Your review was posted.'
    mine.value = { ...mine.value, review }
    await loadReviews()
  } catch (error) {
    formErrors.value = error.messages ?? [error.message]
  } finally {
    saving.value = false
  }
}

async function remove() {
  message.value = ''
  formErrors.value = []
  saving.value = true
  try {
    await deleteMyReview(props.toolTypeId)
    mine.value = { ...mine.value, review: null }
    rating.value = null
    comment.value = ''
    message.value = 'Your review was deleted.'
    await loadReviews()
  } catch (error) {
    formErrors.value = error.messages ?? [error.message]
  } finally {
    saving.value = false
  }
}

onMounted(loadReviews)
let demoScrolled = false
watch([summary, mine], ([loadedSummary, loadedMine]) => {
  if (!demoScrolled && import.meta.env.VITE_DEMO_RUN_ID && route.hash === '#reviews-heading' && loadedSummary && loadedMine) {
    demoScrolled = true
    nextTick(() => document.getElementById('reviews-heading')?.scrollIntoView({ block: 'start' }))
  }
})
// The login is restored after the page loads, so this also runs once the account is known.
watch(() => auth.account?.username, loadMine, { immediate: true })
</script>

<template>
  <section class="reviews" aria-labelledby="reviews-heading">
    <h2 id="reviews-heading">Reviews</h2>
    <ErrorMessage :messages="errors" />

    <template v-if="summary">
      <p v-if="!summary.count" class="muted">No reviews yet.</p>
      <p v-else class="summary">
        <StarRating :rating="summary.averageRating" />
        <span>{{ summary.averageRating.toFixed(1) }} out of 5 · {{ reviewCount }}</span>
      </p>

      <ul v-if="summary.count" class="review-list">
        <li v-for="review in summary.reviews" :key="review.id" class="card review">
          <div class="review-header">
            <StarRating :rating="review.rating" />
            <strong>{{ review.authorUsername ?? 'Customer' }}</strong>
            <span class="muted">{{ formatDate(review.date) }}</span>
          </div>
          <p v-if="review.comment" class="review-comment">{{ review.comment }}</p>
        </li>
      </ul>
    </template>

    <p v-if="!auth.account" class="muted">
      <RouterLink :to="{ path: '/login', query: { redirect: route.fullPath } }">Log in</RouterLink>
      to leave a review.
    </p>

    <form v-else-if="mine" class="card review-form" novalidate @submit.prevent="submit">
      <h3>{{ hasReview ? 'Your review' : 'Leave a review' }}</h3>
      <p v-if="!canReview" id="review-blocked" class="muted">{{ mine.reason }}.</p>

      <fieldset class="form-field" :disabled="!canReview">
        <legend>Rating</legend>
        <div class="rating-choices">
          <div v-for="star in 5" :key="star" class="choice">
            <input
              :id="`review-rating-${star}`"
              v-model="rating"
              type="radio"
              name="review-rating"
              :value="star"
            />
            <label :for="`review-rating-${star}`">{{ star }} star{{ star === 1 ? '' : 's' }}</label>
          </div>
        </div>
      </fieldset>

      <div class="form-field">
        <label for="review-comment">Comment (optional)</label>
        <textarea
          id="review-comment"
          v-model="comment"
          rows="4"
          :maxlength="MAX_COMMENT_LENGTH"
          :disabled="!canReview"
        ></textarea>
        <p class="form-hint">{{ comment.length }} / {{ MAX_COMMENT_LENGTH }} characters</p>
      </div>

      <ErrorMessage :messages="formErrors" />
      <p v-if="message" class="message message-success" role="status">{{ message }}</p>

      <div class="form-actions">
        <!-- Disabled buttons don't get hover events in every browser, so the tooltip is on a wrapper. -->
        <span :title="canReview ? undefined : mine.reason">
          <button
            type="submit"
            class="button"
            :disabled="!canReview || saving"
            :aria-describedby="canReview ? undefined : 'review-blocked'"
          >
            {{ saving ? 'Saving…' : hasReview ? 'Update review' : 'Leave review' }}
          </button>
        </span>
        <button
          v-if="hasReview"
          type="button"
          class="button button-danger"
          :disabled="saving"
          @click="remove"
        >
          Delete review
        </button>
      </div>
    </form>
  </section>
</template>

<style scoped>
.reviews {
  margin-top: 2.5rem;
}

.reviews h2 {
  margin-bottom: 0.75rem;
  font-size: 1.25rem;
}

.summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 1rem;
  font-weight: 600;
}

.review-list {
  margin: 0 0 1.5rem;
  padding: 0;
  list-style: none;
}

.review-list .card + .card {
  margin-top: 0.75rem;
}

.review {
  padding: 1rem 1.25rem;
}

.review-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.35rem 0.75rem;
}

/* Keeps the customer's line breaks. */
.review-comment {
  max-width: 65ch;
  margin-top: 0.5rem;
  white-space: pre-line;
  overflow-wrap: anywhere;
}

.review-form {
  max-width: 38rem;
}

.review-form h3 {
  margin-bottom: 0.75rem;
}

fieldset.form-field {
  padding: 0;
  border: 0;
}

.rating-choices {
  display: flex;
  flex-wrap: wrap;
  gap: 0 1.25rem;
}

.form-field textarea {
  max-width: 100%;
  resize: vertical;
}

.form-actions span {
  display: inline-block;
}
</style>
