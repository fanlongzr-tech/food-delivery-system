import { ref } from 'vue'

/**
 * Keyset pagination helper. The loader receives the opaque cursor (null for the first page)
 * and returns { records, nextCursor, hasMore }.
 */
export function useInfiniteList(loader) {
  const items = ref([])
  const cursor = ref(null)
  const hasMore = ref(true)
  const loading = ref(false)
  const loaded = ref(false)
  let token = 0

  async function loadMore(reset = false) {
    if (!reset && (loading.value || !hasMore.value)) return
    if (reset) {
      items.value = []
      cursor.value = null
      hasMore.value = true
      loaded.value = false
    }
    const myToken = ++token
    loading.value = true
    try {
      const page = await loader(reset ? null : cursor.value)
      if (myToken !== token) return
      const records = page?.records || []
      items.value = reset ? records : [...items.value, ...records]
      cursor.value = page?.nextCursor || null
      hasMore.value = Boolean(page?.hasMore)
      loaded.value = true
    } finally {
      if (myToken === token) {
        loading.value = false
      }
    }
  }

  function reset() {
    return loadMore(true)
  }

  return { items, cursor, hasMore, loading, loaded, loadMore, reset }
}
