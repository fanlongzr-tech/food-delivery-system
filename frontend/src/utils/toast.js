import { reactive } from 'vue'

export const toasts = reactive([])
let seq = 0

function push(message, tone = 'ink') {
  const id = ++seq
  toasts.push({ id, message, tone })
  window.setTimeout(() => dismiss(id), 3600)
}

export function dismiss(id) {
  const index = toasts.findIndex((item) => item.id === id)
  if (index > -1) toasts.splice(index, 1)
}

export const toast = {
  success: (message) => push(message, 'success'),
  error: (message) => push(message, 'error'),
  warning: (message) => push(message, 'warning'),
  info: (message) => push(message, 'info')
}
