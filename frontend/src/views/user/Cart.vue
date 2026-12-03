<template>
  <div class="page page--cart">
    <div class="wrap page--narrow">
      <header class="page-head">
        <div>
          <p class="eyebrow">Your order</p>
          <h1>The docket</h1>
        </div>
        <div v-if="cart.items.length" class="page-head__aside">
          <button type="button" class="btn btn--text" @click="clear">Clear the docket</button>
        </div>
      </header>

      <PageSkeleton v-if="loading" :count="3" />

      <template v-else>
        <div v-if="cart.items.length" class="cart-layout">
          <div>
            <div class="cart-lines">
              <div v-for="item in cart.items" :key="item.id" class="cart-line">
                <FoodThumb :name="item.name" :src="dishPhoto(item.name)" />
                <div>
                  <div class="cart-line__name">{{ item.name }}</div>
                  <div class="cart-line__meta">
                    {{ item.dishFlavor || 'No options' }} · {{ money(item.amount) }} each
                  </div>
                  <div class="cart-line__controls">
                    <QtyStepper
                      :model-value="item.number"
                      :min="1"
                      :max="99"
                      :label="item.name"
                      @update:model-value="changeNumber(item, $event)"
                    />
                    <button type="button" class="btn btn--text" @click="remove(item)">
                      Remove
                    </button>
                  </div>
                </div>
                <div class="cart-line__end">
                  <span class="cart-line__price">{{ money(item.subtotal) }}</span>
                </div>
              </div>
            </div>

            <p class="small muted" style="margin-top: 16px">
              Stock is held only when you place the order. If something sells out first, checkout
              will say which line changed.
            </p>
          </div>

          <aside class="summary">
            <h3>Summary</h3>
            <div class="summary__rows">
              <div>
                <span>{{ plural(cart.totalNumber, 'item') }}</span>
                <span>{{ money(cart.totalAmount) }}</span>
              </div>
              <div>
                <span>Packaging</span>
                <span>{{ money(PACK_FEE) }}</span>
              </div>
            </div>
            <div class="summary__total">
              <span>Payable</span>
              <strong>{{ money(total) }}</strong>
            </div>
            <router-link to="/checkout" class="btn btn--primary btn--block cart-checkout">
              Go to checkout
            </router-link>
            <p class="summary__note">
              The server recalculates the amount and deducts stock in one transaction. A retry with
              the same key cannot charge you twice.
            </p>
          </aside>
        </div>

        <EmptyState
          v-else
          title="Nothing on the docket"
          description="Pick a dish from the menu and it will appear here, priced and ready to send."
        >
          <template #actions>
            <router-link to="/" class="btn btn--primary">Browse the menu</router-link>
          </template>
        </EmptyState>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import QtyStepper from '@/components/QtyStepper.vue'
import { clearCart, getCart, removeCart, updateCart } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { confirmDialog } from '@/utils/dialog'
import { money, plural } from '@/utils/format'
import { dishPhoto } from '@/utils/photos'
import { PACK_FEE, totalWithPack } from '@/utils/pricing'
import { toast } from '@/utils/toast'

const cart = useCartStore()
const loading = ref(true)
const total = computed(() => totalWithPack(cart.totalAmount))
let token = 0

onMounted(load)

async function load() {
  loading.value = true
  try {
    cart.setCart(await getCart())
  } catch {
    /* reported by the request layer */
  } finally {
    loading.value = false
  }
}

async function changeNumber(item, value) {
  if (!value || value === item.number) return
  const mine = ++token
  cart.updateItemLocally(item.id, value)
  try {
    const data = await updateCart(item.id, value)
    if (mine === token) cart.setCart(data)
  } catch {
    if (mine === token) await load()
  }
}

async function remove(item) {
  const mine = ++token
  cart.removeItemLocally(item.id)
  try {
    const data = await removeCart(item.id)
    if (mine === token) cart.setCart(data)
  } catch {
    if (mine === token) await load()
  }
}

async function clear() {
  const confirmed = await confirmDialog({
    title: 'Clear the docket?',
    message: 'Every line will be removed. The kitchen has not seen this order yet.',
    confirmText: 'Clear everything',
    cancelText: 'Keep it',
    danger: true
  })
  if (!confirmed) return
  try {
    cart.setCart(await clearCart())
    toast.success('Docket cleared')
  } catch {
    /* reported by the request layer */
  }
}
</script>
