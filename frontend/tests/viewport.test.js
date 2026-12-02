import { describe, expect, it } from 'vitest'
import { resolveBreakpoint } from '../src/composables/useViewport.js'

describe('resolveBreakpoint', () => {
  it('maps the five tiers at their boundaries', () => {
    expect(resolveBreakpoint(375)).toBe('xs')
    expect(resolveBreakpoint(639)).toBe('xs')
    expect(resolveBreakpoint(640)).toBe('sm')
    expect(resolveBreakpoint(767)).toBe('sm')
    expect(resolveBreakpoint(768)).toBe('md')
    expect(resolveBreakpoint(1023)).toBe('md')
    expect(resolveBreakpoint(1024)).toBe('lg')
    expect(resolveBreakpoint(1279)).toBe('lg')
    expect(resolveBreakpoint(1280)).toBe('xl')
    expect(resolveBreakpoint(1920)).toBe('xl')
  })
})
