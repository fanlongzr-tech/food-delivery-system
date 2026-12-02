import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useCartStore = defineStore('cart', () => {
  const items = ref([])
  const totalAmount = ref(0)
  const totalNumber = ref(0)

  function setCart(cart) {
    items.value = cart?.items || []
    totalAmount.value = cart?.totalAmount || 0
    totalNumber.value = cart?.totalNumber || 0
  }

  function clear() {
    items.value = []
    totalAmount.value = 0
    totalNumber.value = 0
  }

  return { items, totalAmount, totalNumber, setCart, clear }
})
