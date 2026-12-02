import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useCartStore = defineStore('cart', () => {
  const items = ref([])
  const totalAmount = ref(0)
  const totalNumber = ref(0)

  function recalculate() {
    totalNumber.value = items.value.reduce((sum, item) => sum + Number(item.number || 0), 0)
    totalAmount.value = items.value.reduce(
      (sum, item) => sum + Number(item.amount || 0) * Number(item.number || 0),
      0
    )
  }

  function setCart(cart) {
    items.value = cart?.items || []
    totalAmount.value = cart?.totalAmount || 0
    totalNumber.value = cart?.totalNumber || 0
  }

  /** Optimistic quantity change; the server response replaces the whole cart when it arrives. */
  function updateItemLocally(id, number) {
    const item = items.value.find((entry) => entry.id === id)
    if (!item) return
    item.number = number
    item.subtotal = Number(item.amount || 0) * number
    recalculate()
  }

  /** Optimistic removal; restored by a reload if the request fails. */
  function removeItemLocally(id) {
    items.value = items.value.filter((entry) => entry.id !== id)
    recalculate()
  }

  function clear() {
    items.value = []
    totalAmount.value = 0
    totalNumber.value = 0
  }

  return {
    items,
    totalAmount,
    totalNumber,
    setCart,
    updateItemLocally,
    removeItemLocally,
    clear
  }
})
