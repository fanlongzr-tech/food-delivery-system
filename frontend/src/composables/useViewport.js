import { computed, onMounted, onUnmounted, ref } from 'vue'

export function useViewport() {
  const width = ref(window.innerWidth)

  const isMobile = computed(() => width.value < 900)

  function onResize() {
    width.value = window.innerWidth
  }

  onMounted(() => window.addEventListener('resize', onResize))
  onUnmounted(() => window.removeEventListener('resize', onResize))

  return { width, isMobile }
}
