import { reactive } from 'vue'

export const dialogState = reactive({
  open: false,
  kind: 'confirm',
  title: '',
  message: '',
  value: '',
  placeholder: '',
  confirmText: 'Confirm',
  cancelText: 'Cancel',
  danger: false,
  required: false,
  error: '',
  resolve: null
})

function open(options) {
  return new Promise((resolve) => {
    Object.assign(dialogState, {
      open: true,
      error: '',
      resolve,
      ...options
    })
  })
}

export function confirmDialog({
  title,
  message = '',
  confirmText = 'Confirm',
  cancelText = 'Cancel',
  danger = false
}) {
  return open({ kind: 'confirm', title, message, confirmText, cancelText, danger })
}

export function promptDialog({
  title,
  message = '',
  value = '',
  placeholder = '',
  confirmText = 'Confirm',
  cancelText = 'Cancel',
  required = false,
  danger = false
}) {
  return open({
    kind: 'prompt',
    title,
    message,
    value,
    placeholder,
    confirmText,
    cancelText,
    required,
    danger
  })
}

export function closeDialog(confirmed) {
  const { kind, value, required, resolve } = dialogState
  if (confirmed && kind === 'prompt' && required && !value.trim()) {
    dialogState.error = 'This field is required.'
    return
  }
  dialogState.open = false
  resolve?.(confirmed ? (kind === 'prompt' ? value : true) : null)
  dialogState.resolve = null
}
