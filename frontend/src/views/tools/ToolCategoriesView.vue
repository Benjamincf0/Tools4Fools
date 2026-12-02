<script setup>
import { RouterLink } from 'vue-router'
import { TOOL_CATEGORIES, categoryImageUrl, categorySlug } from '../../services/tools'
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Tools</h1>
        <p>Choose a category to see the tools you can rent.</p>
      </div>
    </header>

    <ul class="tile-grid">
      <li v-for="(label, category) in TOOL_CATEGORIES" :key="category">
        <RouterLink
          class="tile"
          :to="{ name: 'tool-category', params: { category: categorySlug(category) } }"
        >
          <!-- Empty alt: the category name below already says what the picture shows. -->
          <img :src="categoryImageUrl(category)" alt="" />
          <span class="tile-title">{{ label }}</span>
        </RouterLink>
      </li>
    </ul>
  </main>
</template>
