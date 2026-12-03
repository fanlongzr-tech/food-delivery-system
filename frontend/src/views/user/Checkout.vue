<template>
  <div class="page">
    <div class="wrap">
      <header class="page-head">
        <div>
          <p class="eyebrow">Almost there</p>
          <h1>Checkout</h1>
        </div>
        <div class="page-head__aside">
          <router-link to="/cart" class="btn btn--text">← Back to the docket</router-link>
        </div>
      </header>

      <PageSkeleton v-if="loading" :count="3" />

      <EmptyState
        v-else-if="!cart.items.length"
        title="Your docket is empty"
        description="Add a dish before checking out. The kitchen only starts when an order is placed."
      >
        <template #actions>
          <router-link to="/" class="btn btn--primary">Browse the menu</router-link>
        </template>
      </EmptyState>

      <div v-else class="checkout-layout">
        <div>
          <section class="checkout-block">
            <div class="checkout-block__head">
              <h3>Delivery address</h3>
              <router-link to="/address" class="btn btn--text">Manage addresses</router-link>
            </div>

            <div v-if="addresses.length">
              <label
                v-for="address in addresses"
                :key="address.id"
                class="address-option"
                :class="{ 'is-selected': addressId === address.id }"
              >
                <input
                  v-model="addressId"
                  type="radio"
                  name="address"
                  :value="address.id"
                  class="visually-hidden"
                />
                <span class="address-option__mark" aria-hidden="true"></span>
                <span>
                  <span class="address-option__name">
                    {{ address.consignee }}
                    <span class="muted small">{{ address.phone }}</span>
                    <span v-if="address.isDefault === 1" class="tag">Default</span>
                    <span v-if="address.label" class="tag">{{ address.label }}</span>
                  </span>
                  <span class="address-option__line">{{ addressLine(address) }}</span>
                </span>
              </label>
            </div>

            <EmptyState
              v-else
              title="No delivery address"
              description="Add one address and checkout will preselect it next time."
            >
              <template #actions>
                <router-link to="/address" class="btn btn--primary">Add an address</router-link>
              </template>
            </EmptyState>
          </section>

          <section class="checkout-block">
            <div class="checkout-block__head">
              <h3>On the docket</h3>
              <span class="muted small">{{ plural(cart.totalNumber, 'item') }}</span>
            </div>
            <div v-for="item in cart.items" :key="item.id" class="checkout-item">
              <FoodThumb :name="item.name" :src="dishPhoto(item.name)" />
              <div>
                <div class="checkout-item__name">{{ item.name }}</div>
                <div class="checkout-item__meta">
                  {{ item.dishFlavor || 'No options' }} · × {{ item.number }}
                </div>
              </div>
              <span class="money">{{ money(item.subtotal) }}</span>
            </div>
          </section>

          <section class="checkout-block">
            <div class="checkout-block__head">
              <h3>Notes for the kitchen</h3>
              <span class="muted small">{{ remark.length }}/100</span>
            </div>
            <label class="field">
              <span class="visually-hidden">Notes for the kitchen</span>
              <textarea
                v-model="remark"
                class="textarea"
                maxlength="100"
                placeholder="Allergies, gate code, no cutlery…"
              ></textarea>
            </label>

            <div class="tableware-row">
              <div>
                <div class="field-label">Tableware sets</div>
                <p class="micro muted">Skip it and the rider brings none.</p>
              </div>
              <QtyStepper v-model="tableware" :min="0" :max="20" label="Tableware" />
            </div>
          </section>
        </div>

        <aside class="summary">
          <h3>Summary</h3>
          <div class="summary__rows">
            <div>
              <span>Items</span>
              <span>{{ money(cart.totalAmount) }}</span>
            </div>
            <div>
              <span>Packaging</span>
              <span>{{ money(PACK_FEE) }}</span>
            </div>
            <div>
              <span>Delivery</span>
              <span>Free</span>
            </div>
          </div>
          <div class="summary__total">
            <span>Payable</span>
            <strong>{{ money(total) }}</strong>
          </div>
          <button
            type="button"
            class="btn btn--primary btn--block"
            :disabled="!addressId || submitting"
            @click="submit"
          >
            {{ submitting ? 'Sending to the kitchen…' : 'Place order' }}
          </button>
          <p class="summary__note">
            The server recalculates the total and holds the stock in one transaction. A retry with
            the same key cannot create a second order.
          </p>
        </aside>
      </div>

      <AppModal v-model="issue.visible" :title="issue.title">
        <p class="muted small" style="line-height: 1.6">{{ issue.message }}</p>
        <div class="issue-list">
          <div v-for="item in issue.items" :key="`${item.type}-${item.id}`" class="issue-line">
            <strong>{{ item.name }}</strong>
            <span v-if="issue.kind === 'stock'" class="muted small">
              Asked {{ item.requested }} · {{ item.stock }} left
            </span>
            <span v-else class="tag tag--red">Off sale</span>
          </div>
        </div>
        <template #footer>
          <button type="button" class="btn btn--quiet" @click="issue.visible = false">Close</button>
          <router-link to="/cart" class="btn btn--ink" @click="issue.visible = false">
            Adjust the docket
          </router-link>
        </template>
      </AppModal>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppModal from '@/components/AppModal.vue'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import QtyStepper from '@/components/QtyStepper.vue'
import { checkout, getAddresses, getCart } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { money, plural, uuid } from '@/utils/format'
import { dishPhoto } from '@/utils/photos'
import { PACK_FEE, totalWithPack } from '@/utils/pricing'
import { toast } from '@/utils/toast'

const router = useRouter()
const cart = useCartStore()

const loading = ref(true)
const submitting = ref(false)
const addresses = ref([])
const addressId = ref(null)
const remark = ref('')
const tableware = ref(1)
const idempotencyKey = uuid()

const issue = reactive({
  visible: false,
  kind: 'stock',
  title: '',
  message: '',
  items: []
})

const total = computed(() => totalWithPack(cart.totalAmount))

onMounted(load)

async function load() {
  loading.value = true
  try {
    const [cartData, addressData] = await Promise.all([getCart(), getAddresses()])
    cart.setCart(cartData)
    addresses.value = addressData || []
    const preferred = addresses.value.find((address) => address.isDefault === 1) || addresses.value[0]
    if (!addressId.value) addressId.value = preferred?.id ?? null
  } catch {
    /* reported by the request layer */
  } finally {
    loading.value = false
  }
}

function addressLine(address) {
  return [address.provinceName, address.cityName, address.districtName, address.detail]
    .filter(Boolean)
    .join(' ')
}

async function submit() {
  if (!addressId.value) {
    toast.warning('Choose a delivery address')
    return
  }
  if (submitting.value) return
  submitting.value = true
  try {
    const result = await checkout(
      {
        addressBookId: addressId.value,
        remark: remark.value || null,
        tablewareNumber: tableware.value,
        tablewareStatus: 1
      },
      idempotencyKey
    )
    cart.clear()
    toast.success(`Order ${result.orderNumber} sent to the kitchen`)
    router.replace(`/orders/${result.orderId}`)
  } catch (error) {
    if (error.code === 42201) {
      issue.kind = 'stock'
      issue.title = 'The stock moved'
      issue.message = 'Some lines no longer have enough stock. Nothing was charged — adjust the docket and send it again.'
      issue.items = error.details || []
      issue.visible = true
      await load()
    } else if (error.code === 42202) {
      issue.kind = 'off-sale'
      issue.title = 'A dish came off sale'
      issue.message = 'One line is no longer available tonight. Remove it and place the order again.'
      issue.items = error.details || []
      issue.visible = true
      await load()
    } else if (error.code === 42200) {
      toast.warning('Your docket is empty')
      router.push('/cart')
    } else if (error.code === 40901) {
      toast.error('This checkout key was already used. Reload the page to start a new order.')
    } else {
      toast.error(error.message || 'Checkout failed')
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
  border: 0;
}

.tableware-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
}

.issue-list {
  display: flex;
  flex-direction: column;
  margin-top: 14px;
  border-top: 1px solid var(--line);
}

.issue-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 9px 0;
  border-bottom: 1px solid var(--line);
  font-size: 13.5px;
}
</style>
