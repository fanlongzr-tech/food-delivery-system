import { computed, onMounted, onUnmounted, ref } from 'vue'

export const BREAKPOINTS = {
  sm: 640,
  md: 768,
  lg: 1024,
  xl: 1280
}

export function resolveBreakpoint(width) {
  if (width >= BREAKPOINTS.xl) return 'xl'
  if (width >= BREAKPOINTS.lg) return 'lg'
  if (width >= BREAKPOINTS.md) return 'md'
  if (width >= BREAKPOINTS.sm) return 'sm'
  return 'xs'
}

/**
 * Five-tier breakpoint helper (§10.1). CSS is mobile-first; this only drives structural switches
 * (table vs cards, tab bar vs sidebar) — never user-agent sniffing.
 */
export function useViewport() {
  const width = ref(typeof window === 'undefined' ? BREAKPOINTS.xl : window.innerWidth)
  const height = ref(typeof window === 'undefined' ? 800 : window.innerHeight)

  const breakpoint = computed(() => resolveBreakpoint(width.value))
  const isMobile = computed(() => width.value < BREAKPOINTS.md) // xs + sm
  const isTablet = computed(() => breakpoint.value === 'md')
  const isDesktop = computed(() => width.value >= BREAKPOINTS.lg) // lg + xl
  const isWide = computed(() => width.value >= BREAKPOINTS.xl)

  function onResize() {
    width.value = window.innerWidth
    height.value = window.innerHeight
  }

  onMounted(() => window.addEventListener('resize', onResize))
  onUnmounted(() => window.removeEventListener('resize', onResize))

  return { width, height, breakpoint, isMobile, isTablet, isDesktop, isWide }
}
