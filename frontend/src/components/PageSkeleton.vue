<template>
  <div class="skeleton-stack" :class="`skeleton-${variant}`" aria-busy="true" aria-label="Loading">
    <div v-for="row in count" :key="row" class="skeleton-row">
      <div v-if="variant !== 'table'" class="skeleton" :style="thumbStyle"></div>
      <div class="skeleton-lines">
        <div class="skeleton skeleton-line" :style="{ width: `${70 + ((row * 7) % 25)}%` }"></div>
        <div class="skeleton skeleton-line" style="width: 45%"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  variant: { type: String, default: 'list' },
  count: { type: Number, default: 3 }
})

const thumbStyle = computed(() =>
  props.variant === 'table' ? {} : { width: '72px', height: '72px', flex: '0 0 72px' }
)
</script>

<style scoped>
.skeleton-lines {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex: 1;
}

.skeleton-table .skeleton-row + .skeleton-row {
  border-top: 1px solid var(--line-soft);
  padding-top: 14px;
}
</style>
