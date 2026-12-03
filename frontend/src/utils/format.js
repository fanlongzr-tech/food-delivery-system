export function money(value) {
  const number = Number(value || 0)
  return `¥${number.toFixed(2)}`
}

export const STATUS = {
  1: { label: 'Pending payment', type: 'warning', short: 'Pending' },
  2: { label: 'New order', type: 'danger', short: 'To accept' },
  3: { label: 'Preparing', type: 'primary', short: 'Preparing' },
  4: { label: 'Delivering', type: 'info', short: 'Delivering' },
  5: { label: 'Completed', type: 'success', short: 'Completed' },
  6: { label: 'Cancelled', type: 'muted', short: 'Cancelled' }
}

export function statusMeta(status) {
  return STATUS[status] || { label: 'Unknown', type: 'info', short: 'Unknown' }
}

export function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function parseFlavorOptions(raw) {
  try {
    const parsed = JSON.parse(raw)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return String(raw || '')
      .split(',')
      .map((item) => item.trim())
      .filter(Boolean)
  }
}

export function initials(name) {
  const text = String(name || '?').trim()
  const parts = text.split(/\s+/)
  if (parts.length > 1) {
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
  }
  return text.slice(0, 2).toUpperCase()
}

export function uuid() {
  if (window.crypto?.randomUUID) {
    return window.crypto.randomUUID()
  }
  const bytes = new Uint8Array(16)
  window.crypto.getRandomValues(bytes)
  bytes[6] = (bytes[6] & 0x0f) | 0x40
  bytes[8] = (bytes[8] & 0x3f) | 0x80
  const hex = [...bytes].map((b) => b.toString(16).padStart(2, '0')).join('')
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`
}

export function plural(count, singular, pluralForm = `${singular}s`) {
  return `${count} ${Number(count) === 1 ? singular : pluralForm}`
}
