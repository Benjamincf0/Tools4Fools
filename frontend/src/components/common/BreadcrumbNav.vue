<script setup>
import { RouterLink } from 'vue-router'

// items: [{ label, to }], from the top level down to the current page. The last item is the
// current page, so it is plain text rather than a link.
defineProps({
  items: { type: Array, required: true },
})
</script>

<template>
  <nav class="breadcrumbs" aria-label="Breadcrumb">
    <ol>
      <li v-for="(item, index) in items" :key="index">
        <span v-if="index === items.length - 1" aria-current="page">{{ item.label }}</span>
        <RouterLink v-else :to="item.to">{{ item.label }}</RouterLink>
      </li>
    </ol>
  </nav>
</template>

<style scoped>
.breadcrumbs {
  margin-bottom: 0.75rem;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 0.9rem;
}

ol {
  display: flex;
  flex-wrap: wrap;
  margin: 0;
  padding: 0;
  list-style: none;
}

/* The separator is drawn by CSS, so screen readers read the list without the ">" signs. */
li + li::before {
  margin: 0 0.5rem;
  color: var(--color-text-muted);
  content: '>';
}

[aria-current='page'] {
  color: var(--color-text-muted);
}
</style>
