<template>
  <div class="page-skeleton" :class="`variant-${variant}`" aria-busy="true" aria-live="polite">
    <template v-if="variant === 'cards'">
      <div v-for="index in count" :key="index" class="ps-card">
        <div class="ps-block ps-thumb"></div>
        <div class="ps-lines">
          <div class="ps-block ps-line w-70"></div>
          <div class="ps-block ps-line w-45"></div>
          <div class="ps-block ps-line w-30"></div>
        </div>
      </div>
    </template>

    <template v-else-if="variant === 'list'">
      <div v-for="index in count" :key="index" class="ps-row">
        <div class="ps-block ps-avatar"></div>
        <div class="ps-lines">
          <div class="ps-block ps-line w-55"></div>
          <div class="ps-block ps-line w-35"></div>
        </div>
        <div class="ps-block ps-line w-15"></div>
      </div>
    </template>

    <template v-else-if="variant === 'detail'">
      <div class="ps-block ps-line w-40" style="height: 26px"></div>
      <div class="ps-block ps-line w-25"></div>
      <div class="ps-detail-grid">
        <div v-for="index in 2" :key="index" class="ps-panel">
          <div class="ps-block ps-line w-35"></div>
          <div class="ps-block ps-line w-90"></div>
          <div class="ps-block ps-line w-75"></div>
          <div class="ps-block ps-line w-80"></div>
        </div>
      </div>
    </template>

    <template v-else>
      <div class="ps-table">
        <div class="ps-table-head">
          <div v-for="index in 5" :key="index" class="ps-block ps-line"></div>
        </div>
        <div v-for="index in count" :key="index" class="ps-table-row">
          <div v-for="cell in 5" :key="cell" class="ps-block ps-line"></div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
defineProps({
  variant: {
    type: String,
    default: 'table',
    validator: (value) => ['cards', 'list', 'table', 'detail'].includes(value)
  },
  count: { type: Number, default: 5 }
})
</script>
