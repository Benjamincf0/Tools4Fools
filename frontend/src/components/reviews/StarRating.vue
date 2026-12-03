<script setup>
import { computed } from 'vue'

const props = defineProps({
  // 0 to 5; averages are rounded to the nearest whole star for display.
  rating: { type: Number, required: true },
})

const filled = computed(() => Math.round(props.rating))
const label = computed(() => {
  const value = Number.isInteger(props.rating) ? props.rating : props.rating.toFixed(1)
  return `${value} out of 5 stars`
})
</script>

<template>
  <span class="stars" role="img" :aria-label="label">
    <span
      v-for="star in 5"
      :key="star"
      :class="star <= filled ? 'star-filled' : 'star-empty'"
      aria-hidden="true"
      >{{ star <= filled ? '★' : '☆' }}</span
    >
  </span>
</template>

<style scoped>
.stars {
  display: inline-flex;
  gap: 0.1rem;
  font-size: 1.15rem;
  line-height: 1;
}

.star-filled {
  color: var(--color-primary);
}

/* A hollow star, so filled and empty differ by shape and not only by colour. */
.star-empty {
  color: var(--color-input-border);
}
</style>
