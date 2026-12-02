<template>
  <div class="page">
    <div class="section-title">
      <div>
        <div class="eyebrow">Almost there</div>
        <h2>Checkout</h2>
      </div>
      <el-button text @click="router.push('/cart')">Back to cart</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="detail" />

    <EmptyState
      v-else-if="!cart.items.length"
      class="surface"
      title="Your cart is empty"
      description="Add a dish before checking out."
    >
      <template #actions>
        <el-button type="primary" @click="router.push('/')">Browse the menu</el-button>
      </template>
    </EmptyState>

    <div v-else class="checkout-grid">
      <div>
        <div class="panel">
          <div class="panel-title">
            <span>Delivery address</span>
            <router-link to="/address" class="muted" style="font-size: 12px; font-weight: 700">
              Manage addresses →
            </router-link>
          </div>
          <div v-if="addresses.length" class="address-list">
            <div
              v-for="address in addresses"
              :key="address.id"
              class="address-card"
              :class="{ selected: addressId === address.id }"
              @click="addressId = address.id"
            >
              <div style="flex: 1">
                <div class="row" style="flex-wrap: wrap">
                  <strong>{{ address.consignee }}</strong>
                  <span class="muted" style="font-size: 13px">{{ address.phone }}</span>
                  <el-tag v-if="address.isDefault === 1" size="small" round>Default</el-tag>
                </div>
                <div class="muted" style="font-size: 13px; margin-top: 4px; line-height: 1.45">
                  {{ addressLine(address) }}
                </div>
              </div>
              <el-radio :model-value="addressId" :value="address.id" />
            </div>
          </div>
          <EmptyState
            v-else
            title="No delivery address"
            description="Add an address before placing the order."
          >
            <template #actions>
              <el-button type="primary" @click="router.push('/address')">Add address</el-button>
            </template>
          </EmptyState>
        </div>

        <div class="panel">
          <div class="panel-title">
            <span>Order items</span>
            <span class="muted" style="font-size: 12px">
              {{ cart.totalNumber }} item{{ cart.totalNumber === 1 ? '' : 's' }}
            </span>
          </div>
          <div v-for="item in cart.items" :key="item.id" class="checkout-item">
            <FoodThumb :name="item.name" :seed="item.dishId || item.setmealId || item.id" />
            <div style="flex: 1; min-width: 0">
              <strong>{{ item.name }}</strong>
              <div class="muted" style="font-size: 12px">
                {{ item.dishFlavor || 'No options' }} · × {{ item.number }}
              </div>
            </div>
            <span class="price">{{ money(item.subtotal) }}</span>
          </div>
        </div>

        <div class="panel">
          <div class="panel-title">Notes for the kitchen</div>
          <el-input
            v-model="remark"
            type="textarea"
            :rows="3"
            maxlength="100"
            show-word-limit
            placeholder="Allergies, gate code, no cutlery, ..."
          />
          <div class="row" style="margin-top: 14px; justify-content: space-between">
            <span style="font-weight: 600">Tableware sets</span>
            <el-input-number v-model="tableware" :min="0" :max="20" />
          </div>
        </div>
      </div>

      <div>
        <div class="panel sticky-summary">
          <div class="panel-title">Summary</div>
          <div class="summary-row">
            <span>Items</span>
            <span>{{ money(cart.totalAmount) }}</span>
          </div>
          <div class="summary-row">
            <span>Packaging</span>
            <span>{{ money(PACK_FEE) }}</span>
          </div>
          <div class="summary-total">
            <span>Payable</span>
            <span class="price">{{ money(total) }}</span>
          </div>
          <el-button
            type="primary"
            size="large"
            style="width: 100%; margin-top: 16px"
            :loading="submitting"
            :disabled="!addressId"
            @click="submit"
          >
            Place order
          </el-button>
          <div class="admin-note" style="margin-top: 10px">
            The server recalculates the amount and deducts stock atomically. If the network drops,
            retry with the same idempotency key.
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="issue.visible" :title="issue.title" width="min(480px, 92vw)">
      <p class="muted" style="margin-bottom: 12px; line-height: 1.5">{{ issue.message }}</p>
      <div v-for="item in issue.items" :key="`${item.type}-${item.id}`" class="drawer-line">
        <strong style="flex: 1">{{ item.name }}</strong>
        <span v-if="issue.kind === 'stock'" class="muted">
          Requested {{ item.requested }} · {{ item.stock }} left
        </span>
        <el-tag v-else type="info" size="small">Unavailable</el-tag>
      </div>
      <template #footer>
        <el-button type="primary" @click="issue.visible = false">OK</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import { checkout, getAddresses, getCart } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { money, uuid } from '@/utils/format'

const PACK_FEE = 2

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

const total = computed(() => (Number(cart.totalAmount || 0) + PACK_FEE).toFixed(2))

onMounted(load)

async function load() {
  loading.value = true
  try {
    const [cartData, addressData] = await Promise.all([getCart(), getAddresses()])
    cart.setCart(cartData)
    addresses.value = addressData || []
    const preferred = addresses.value.find((address) => address.isDefault === 1) || addresses.value[0]
    addressId.value = preferred?.id ?? null
  } catch {
    // Interceptor shows the message.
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
    ElMessage.warning('Select a delivery address')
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
    ElMessage.success(`Order ${result.orderNumber} placed`)
    router.replace(`/orders/${result.orderId}`)
  } catch (error) {
    if (error.code === 42201) {
      issue.kind = 'stock'
      issue.title = 'Stock changed'
      issue.message = 'Some items no longer have enough stock. Adjust the cart and try again.'
      issue.items = error.details || []
      issue.visible = true
      await load()
    } else if (error.code === 42202) {
      issue.kind = 'off-sale'
      issue.title = 'Item unavailable'
      issue.message = 'An item in the cart was taken off sale. Remove it and try again.'
      issue.items = error.details || []
      issue.visible = true
      await load()
    } else if (error.code === 42200) {
      ElMessage.warning('Your cart is empty')
      router.push('/cart')
    } else if (error.code === 40901) {
      ElMessage.error('This checkout key was already used. Reload the page to start a new checkout.')
    } else {
      ElMessage.error(error.message || 'Checkout failed')
    }
  } finally {
    submitting.value = false
  }
}
</script>
