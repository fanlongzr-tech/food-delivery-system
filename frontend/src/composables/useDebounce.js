import { onUnmounted } from 'vue'

/**
 * Debounce that can be driven by tests without a Vue component.
 * Returns a function with `cancel()` and `flush()` helpers.
 */
export function createDebounce(fn, delay = 300) {
  let timer = null

  const debounced = (...args) => {
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => {
      timer = null
      fn(...args)
    }, delay)
  }

  debounced.cancel = () => {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  debounced.flush = (...args) => {
    debounced.cancel()
    fn(...args)
  }

  return debounced
}

/** Component-safe wrapper: cancels the pending call when the view unmounts. */
export function useDebounce(fn, delay = 300) {
  const debounced = createDebounce(fn, delay)
  onUnmounted(debounced.cancel)
  return debounced
}
