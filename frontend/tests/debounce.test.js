import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createDebounce } from '../src/composables/useDebounce.js'

describe('createDebounce', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('runs once with the latest arguments after the delay', () => {
    const fn = vi.fn()
    const debounced = createDebounce(fn, 300)

    debounced('first')
    debounced('latest')

    vi.advanceTimersByTime(299)
    expect(fn).not.toHaveBeenCalled()

    vi.advanceTimersByTime(1)
    expect(fn).toHaveBeenCalledTimes(1)
    expect(fn).toHaveBeenCalledWith('latest')
  })

  it('cancel prevents a pending call', () => {
    const fn = vi.fn()
    const debounced = createDebounce(fn, 200)

    debounced()
    debounced.cancel()
    vi.advanceTimersByTime(500)

    expect(fn).not.toHaveBeenCalled()
  })

  it('flush runs immediately and clears the timer', () => {
    const fn = vi.fn()
    const debounced = createDebounce(fn, 200)

    debounced('now')
    debounced.flush('forced')
    vi.advanceTimersByTime(500)

    expect(fn).toHaveBeenCalledTimes(1)
    expect(fn).toHaveBeenCalledWith('forced')
  })
})
