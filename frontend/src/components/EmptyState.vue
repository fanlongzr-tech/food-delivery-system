<template>
  <div class="empty-state empty-state-rich">
    <div class="empty-illustration" aria-hidden="true">
      <svg
        viewBox="0 0 64 64"
        width="58"
        height="58"
        fill="none"
        stroke-width="2.2"
        stroke-linecap="round"
      >
        <circle cx="32" cy="32" r="20" stroke="var(--line-strong)" />
        <circle cx="32" cy="32" r="12" stroke="var(--brand)" opacity="0.45" />
        <path d="M10 8v10M14 8v10M12 18v38" stroke="var(--line-strong)" />
        <path d="M54 8c-4 6-4 12 0 16v32" stroke="var(--line-strong)" />
      </svg>
    </div>
    <h3>{{ title }}</h3>
    <p v-if="description || $slots.default">
      <slot>{{ description }}</slot>
    </p>
    <div v-if="$slots.actions" class="empty-actions">
      <slot name="actions" />
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: 'Nothing here yet' },
  description: { type: String, default: '' }
})
</script>
