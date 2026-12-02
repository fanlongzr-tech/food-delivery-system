import { readonly, ref } from 'vue'

const isDark = ref(false)
let initialized = false

function apply(dark) {
  isDark.value = dark
  document.documentElement.classList.toggle('dark', dark)
}

/**
 * Follow the OS colour scheme. Element Plus dark tokens are enabled by the `dark` class on <html>,
 * set before the first component renders to avoid a light flash.
 */
export function initTheme() {
  if (initialized || typeof window === 'undefined') return
  initialized = true
  const media = window.matchMedia('(prefers-color-scheme: dark)')
  apply(media.matches)
  media.addEventListener('change', (event) => apply(event.matches))
}

export function useSystemTheme() {
  return { isDark: readonly(isDark) }
}
