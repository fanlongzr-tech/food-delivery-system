<template>
  <div class="docket">
    <div class="docket__head">
      <span>Docket</span>
      <span>{{ cart.totalNumber }} item{{ cart.totalNumber === 1 ? '' : 's' }}</span>
    </div>

    <ul v-if="cart.items.length" class="docket__list">
      <li v-for="item in cart.items" :key="item.id" class="docket__item">
        <div>
          <div class="docket__name">{{ item.name }}</div>
          <div class="docket__meta">
            {{ item.dishFlavor || 'No options' }} · {{ money(item.amount) }}
          </div>
        </div>
        <div class="docket__amount">{{ money(item.subtotal) }}</div>
        <div class="docket__controls">
          <QtyStepper
            :model-value="item.number"
            :min="1"
            :max="99"
            :label="item.name"
            @update:model-value="setNumber(item, $event)"
          />
          <button type="button" class="docket__remove" @click="remove(item)">Remove</button>
        </div>
      </li>
    </ul>

    <div v-else class="docket__empty">
      <p>Nothing on the docket yet.</p>
      <router-link to="/" class="link-draw" @click="emit('navigate')">See the menu</router-link>
    </div>

    <template v-if="cart.items.length">
      <div class="docket__totals">
        <div>
          <span>Subtotal</span>
          <span>{{ money(cart.totalAmount) }}</span>
        </div>
        <div>
          <span>Packaging</span>
          <span>{{ money(PACK_FEE) }}</span>
        </div>
        <div class="docket__grand">
          <span>Total</span>
          <span>{{ money(total) }}</span>
        </div>
      </div>

      <router-link
        to="/checkout"
        class="btn btn--primary btn--block docket__action"
        @click="emit('navigate')"
      >
        Checkout
      </router-link>
      <p class="docket__note">Prices and stock are checked again when the kitchen takes the order.</p>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import QtyStepper from '@/components/QtyStepper.vue'
import { getCart, removeCart, updateCart } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { money } from '@/utils/format'
import { PACK_FEE, totalWithPack } from '@/utils/pricing'

const emit = defineEmits(['navigate'])
const cart = useCartStore()
const total = computed(() => totalWithPack(cart.totalAmount))

let token = 0

async function setNumber(item, value) {
  if (!value || value === item.number) return
  const mine = ++token
  cart.updateItemLocally(item.id, value)
  try {
    const data = await updateCart(item.id, value)
    if (mine === token) cart.setCart(data)
  } catch {
    if (mine === token) {
      try {
        cart.setCart(await getCart())
      } catch {
        /* the request layer already reported it */
      }
    }
  }
}

async function remove(item) {
  const mine = ++token
  cart.removeItemLocally(item.id)
  try {
    const data = await removeCart(item.id)
    if (mine === token) cart.setCart(data)
  } catch {
    if (mine === token) {
      try {
        cart.setCart(await getCart())
      } catch {
        /* ignore */
      }
    }
  }
}
</script>

<style scoped>
.docket__empty {
  padding: 18px 0 6px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
  color: var(--muted);
}

.docket__empty .link-draw {
  align-self: flex-start;
  font-size: 12.5px;
  color: var(--lacquer);
}
</style>
