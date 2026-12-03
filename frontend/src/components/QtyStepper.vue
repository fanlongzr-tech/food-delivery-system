<template>
  <div class="stepper">
    <button
      type="button"
      :disabled="modelValue <= min"
      :aria-label="`Decrease ${label}`"
      @click="step(-1)"
    >
      <svg viewBox="0 0 16 16" width="13" height="13" aria-hidden="true">
        <path d="M3 8h10" stroke="currentColor" stroke-width="1.5" />
      </svg>
    </button>
    <output :aria-label="`${label} quantity`">{{ modelValue }}</output>
    <button
      type="button"
      :disabled="modelValue >= max"
      :aria-label="`Increase ${label}`"
      @click="step(1)"
    >
      <svg viewBox="0 0 16 16" width="13" height="13" aria-hidden="true">
        <path d="M8 3v10M3 8h10" stroke="currentColor" stroke-width="1.5" />
      </svg>
    </button>
  </div>
</template>

<script setup>
const props = defineProps({
  modelValue: { type: Number, default: 1 },
  min: { type: Number, default: 1 },
  max: { type: Number, default: 99 },
  label: { type: String, default: 'item' }
})
const emit = defineEmits(['update:modelValue'])

function step(delta) {
  const next = Math.min(props.max, Math.max(props.min, props.modelValue + delta))
  if (next !== props.modelValue) emit('update:modelValue', next)
}
</script>
