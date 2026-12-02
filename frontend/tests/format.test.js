import { describe, expect, it } from 'vitest'
import { formatTime, initials, money, parseFlavorOptions, statusMeta } from '../src/utils/format.js'

describe('money', () => {
  it('formats numbers with two decimals and a yuan sign', () => {
    expect(money(12.5)).toBe('¥12.50')
    expect(money('3')).toBe('¥3.00')
  })

  it('treats empty values as zero', () => {
    expect(money(null)).toBe('¥0.00')
    expect(money(undefined)).toBe('¥0.00')
  })
})

describe('statusMeta', () => {
  it('maps known order statuses', () => {
    expect(statusMeta(1).label).toBe('Pending payment')
    expect(statusMeta(5).type).toBe('success')
  })

  it('falls back for unknown statuses', () => {
    expect(statusMeta(99)).toEqual({ label: 'Unknown', type: 'info', short: 'Unknown' })
  })
})

describe('formatTime', () => {
  it('renders ISO timestamps without seconds', () => {
    expect(formatTime('2026-12-02T10:30:45')).toBe('2026-12-02 10:30')
  })

  it('renders a dash for empty values', () => {
    expect(formatTime(null)).toBe('—')
  })
})

describe('parseFlavorOptions', () => {
  it('parses JSON arrays from the seed data', () => {
    expect(parseFlavorOptions('["Mild","Hot"]')).toEqual(['Mild', 'Hot'])
  })

  it('falls back to comma separated values', () => {
    expect(parseFlavorOptions('Mild, Hot')).toEqual(['Mild', 'Hot'])
  })

  it('returns an empty list for empty input', () => {
    expect(parseFlavorOptions(null)).toEqual([])
    expect(parseFlavorOptions('')).toEqual([])
  })
})

describe('initials', () => {
  it('uses the first and last word', () => {
    expect(initials('Kung Pao Chicken')).toBe('KC')
  })

  it('uses the first two characters for single words', () => {
    expect(initials('Beef')).toBe('BE')
  })

  it('handles empty names', () => {
    expect(initials('')).toBe('?')
  })
})
