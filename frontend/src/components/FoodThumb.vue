<template>
  <div class="dish-thumb" :class="{ 'dish-thumb--wide': wide }">
    <img v-if="src && !failed" :src="src" :alt="name" loading="lazy" decoding="async" @error="failed = true" />
    <span v-else class="dish-thumb__fallback" aria-hidden="true">{{ mark || initial }}</span>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  name: { type: String, default: '' },
  src: { type: String, default: '' },
  mark: { type: String, default: '' },
  wide: { type: Boolean, default: false }
})

const failed = ref(false)
const initial = computed(() => String(props.name || '?').trim().slice(0, 1))

watch(
  () => props.src,
  () => {
    failed.value = false
  }
)
</script>
