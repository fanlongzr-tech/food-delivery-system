<template>
  <button
    type="button"
    class="switch"
    role="switch"
    :aria-checked="modelValue"
    :aria-label="label"
    @click="$emit('update:modelValue', !modelValue)"
  >
    <span class="switch__track" aria-hidden="true"></span>
    <span v-if="label && showLabel">{{ modelValue ? onLabel : offLabel }}</span>
  </button>
</template>

<script setup>
defineProps({
  modelValue: { type: Boolean, default: false },
  label: { type: String, default: '' },
  showLabel: { type: Boolean, default: false },
  onLabel: { type: String, default: 'On' },
  offLabel: { type: String, default: 'Off' }
})
defineEmits(['update:modelValue'])
</script>
