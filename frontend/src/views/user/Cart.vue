<template>
  <div class="page page-narrow">
    <div class="section-title">
      <div>
        <div class="eyebrow">Your order</div>
        <h2>Cart</h2>
      </div>
      <el-button v-if="cart.items.length" text type="danger" @click="clear">Clear cart</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="list" :count="3" />

    <template v-else>
      <div v-if="cart.items.length" class="cart-list">
        <div v-for="item in cart.items" :key="item.id" class="cart-row">
          <FoodThumb :name="item.name" :seed="item.dishId || item.setmealId || item.id" />
          <div class="cart-main">
            <div class="cart-line">
              <strong>{{ item.name }}</strong>
              <span class="price">{{ money(item.subtotal) }}</span>
            </div>
            <div class="muted" style="font-size: 12px; margin-top: 3px">
              {{ item.dishFlavor || 'No options' }} · {{ money(item.amount) }} each
            </div>
            <div class="row" style="margin-top: 9px">
              <el-input-number
                :model-value="item.number"
                :min="1"
                :max="99"
                size="small"
                @change="(value) => changeNumber(item, value)"
              />
              <el-button text type="danger" size="small" @click="remove(item)">Remove</el-button>
            </div>
          </div>
        </div>
      </div>

      <EmptyState
        v-else
        class="surface"
        title="Your cart is empty"
        description="Pick something from the menu and it will show up here."
      >
        <template #actions>
          <el-button type="primary" @click="router.push('/')">Browse the menu</el-button>
        </template>
      </EmptyState>

      <div v-if="cart.items.length" class="cart-summary">
        <div class="summary-row">
          <span>Items</span>
          <span>{{ cart.totalNumber }}</span>
        </div>
        <div class="summary-row">
          <span>Packaging (added at checkout)</span>
          <span>{{ money(2) }}</span>
        </div>
        <div class="summary-total">
          <span>Items subtotal</span>
          <span class="price">{{ money(cart.totalAmount) }}</span>
        </div>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 14px" @click="router.push('/checkout')">
          Go to checkout
        </el-button>
        <div class="admin-note" style="margin-top: 10px; text-align: center">
          Totals and stock are confirmed by the server at checkout.
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import { clearCart, getCart, removeCart, updateCart } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { money } from '@/utils/format'

const router = useRouter()
const cart = useCartStore()
const loading = ref(true)
let requestToken = 0

onMounted(load)

async function load() {
  loading.value = true
  try {
    cart.setCart(await getCart())
  } catch {
    // Interceptor shows the message.
  } finally {
    loading.value = false
  }
}

async function changeNumber(item, value) {
  if (!value || value === item.number) return
  const token = ++requestToken
  cart.updateItemLocally(item.id, value)
  try {
    const data = await updateCart(item.id, value)
    if (token === requestToken) cart.setCart(data)
  } catch {
    if (token === requestToken) await load()
  }
}

async function remove(item) {
  const token = ++requestToken
  cart.removeItemLocally(item.id)
  try {
    const data = await removeCart(item.id)
    if (token === requestToken) cart.setCart(data)
  } catch {
    if (token === requestToken) await load()
  }
}

async function clear() {
  try {
    await ElMessageBox.confirm('Remove every item from the cart?', 'Clear cart', {
      confirmButtonText: 'Clear',
      cancelButtonText: 'Keep items',
      type: 'warning'
    })
    cart.setCart(await clearCart())
    ElMessage.success('Cart cleared')
  } catch {
    // Cancelled or failed; the interceptor shows request errors.
  }
}
</script>
