<template>
  <div class="cart-panel">
    <div class="cart-panel-head">
      <strong>Your cart</strong>
      <span class="muted">{{ cart.totalNumber }} item{{ cart.totalNumber === 1 ? '' : 's' }}</span>
    </div>

    <div v-if="cart.items.length" class="cart-panel-list">
      <div v-for="item in cart.items" :key="item.id" class="cart-panel-row">
        <FoodThumb :name="item.name" :seed="item.dishId || item.setmealId || item.id" />
        <div class="cart-panel-info">
          <div class="cart-panel-name">{{ item.name }}</div>
          <div class="muted cart-panel-meta">
            {{ money(item.amount) }} · {{ item.dishFlavor || 'No options' }}
          </div>
          <div class="cart-panel-stepper">
            <button
              type="button"
              :aria-label="`Remove one ${item.name}`"
              :disabled="item.number <= 1"
              @click="setNumber(item, item.number - 1)"
            >
              −
            </button>
            <span>{{ item.number }}</span>
            <button
              type="button"
              :aria-label="`Add one ${item.name}`"
              @click="setNumber(item, item.number + 1)"
            >
              +
            </button>
          </div>
        </div>
        <span class="price cart-panel-subtotal">{{ money(item.subtotal) }}</span>
      </div>
    </div>

    <EmptyState
      v-else
      class="cart-panel-empty"
      title="Cart is empty"
      description="Add a dish from the menu to start an order."
    />

    <div v-if="cart.items.length" class="cart-panel-foot">
      <div class="summary-row">
        <span>Subtotal</span>
        <span>{{ money(cart.totalAmount) }}</span>
      </div>
      <div class="summary-row">
        <span>Packaging</span>
        <span>{{ money(PACK_FEE) }}</span>
      </div>
      <div class="summary-total">
        <span>Total</span>
        <span class="price">{{ money(total) }}</span>
      </div>
      <el-button type="primary" size="large" class="cart-panel-checkout" @click="goCheckout">
        Checkout
      </el-button>
      <router-link to="/cart" class="cart-panel-link" @click="emit('navigate')">
        Open full cart →
      </router-link>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import { getCart, updateCart } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { money } from '@/utils/format'

const PACK_FEE = 2

const emit = defineEmits(['navigate'])
const router = useRouter()
const cart = useCartStore()
const total = computed(() => (Number(cart.totalAmount || 0) + PACK_FEE).toFixed(2))
let requestToken = 0

async function setNumber(item, value) {
  if (value < 1) return
  const token = ++requestToken
  cart.updateItemLocally(item.id, value)
  try {
    const data = await updateCart(item.id, value)
    if (token === requestToken) cart.setCart(data)
  } catch {
    if (token === requestToken) {
      try {
        cart.setCart(await getCart())
      } catch {
        // Interceptor shows the message.
      }
    }
  }
}

function goCheckout() {
  emit('navigate')
  router.push('/checkout')
}
</script>
