<template>
  <div class="food-thumb" :class="{ large }" :style="style">
    <img
      v-if="src && !failed"
      :src="src"
      :alt="name"
      loading="lazy"
      decoding="async"
      @error="failed = true"
    />
    <span v-else>{{ label }}</span>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { initials } from '@/utils/format'

const props = defineProps({
  name: { type: String, default: '' },
  seed: { type: Number, default: 1 },
  src: { type: String, default: '' },
  large: { type: Boolean, default: false }
})

const palettes = [
  ['#e85d04', '#f7a34a'],
  ['#2f6f4e', '#7fbf7f'],
  ['#8d3b72', '#d98ab8'],
  ['#2b4f81', '#6b9bd2'],
  ['#7a4b1f', '#c99a5b'],
  ['#4a3f79', '#9887d6'],
  ['#8c2f39', '#d96c74'],
  ['#3d6b73', '#78b3b9']
]

const failed = ref(false)

watch(
  () => props.src,
  () => {
    failed.value = false
  }
)

const style = computed(() => {
  const palette = palettes[Math.abs(Number(props.seed) || 0) % palettes.length]
  return { background: `linear-gradient(135deg, ${palette[0]}, ${palette[1]})` }
})

const label = computed(() => initials(props.name))
</script>
