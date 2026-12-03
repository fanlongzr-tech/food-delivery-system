<template>
  <div class="page">
    <div class="wrap page--narrow">
      <PageSkeleton v-if="loading" variant="detail" :count="4" />

      <template v-else-if="order">
        <div class="detail-head">
          <div>
            <router-link to="/orders" class="btn btn--text">← All orders</router-link>
            <h1>{{ order.number }}</h1>
            <p class="muted small">Placed {{ formatTime(order.orderTime) }}</p>
          </div>
          <div class="page-head__aside">
            <StatusTag :status="order.status" />
            <button type="button" class="btn btn--quiet btn--small" @click="load">Refresh</button>
          </div>
        </div>

        <ol class="timeline" aria-label="Order progress">
          <li
            v-for="(step, index) in steps"
            :key="step"
            class="timeline__step"
            :class="{
              'is-done': order.status !== 6 && index < timelineActive,
              'is-current': order.status !== 6 && index === timelineActive
            }"
          >
            <span>{{ String(index + 1).padStart(2, '0') }}</span>
            {{ step }}
          </li>
        </ol>

        <div v-if="order.status === 6" class="cancel-note">
          <strong>Cancelled.</strong>
          <span>{{ order.cancelReason || order.rejectionReason || 'This order was cancelled.' }}</span>
        </div>

        <div class="detail-layout">
          <div>
            <section class="panel">
              <div class="panel__head">
                <h3>On the docket</h3>
                <span class="muted small">{{ plural(order.items?.length || 0, 'line') }}</span>
              </div>

              <div v-for="item in order.items" :key="item.id" class="checkout-item">
                <FoodThumb :name="item.name" :src="dishPhoto(item.name)" />
                <div>
                  <div class="checkout-item__name">{{ item.name }}</div>
                  <div class="checkout-item__meta">
                    {{ item.dishFlavor || 'No options' }} · {{ money(item.amount) }} ×
                    {{ item.number }}
                  </div>
                </div>
                <span class="money">{{ money(item.subtotal) }}</span>
              </div>

              <div class="detail-totals">
                <div>
                  <span>Items</span>
                  <span>{{ money(itemsTotal) }}</span>
                </div>
                <div>
                  <span>Packaging</span>
                  <span>{{ money(order.packAmount) }}</span>
                </div>
                <div class="detail-totals__grand">
                  <span>Total</span>
                  <strong>{{ money(order.amount) }}</strong>
                </div>
              </div>

              <div v-if="order.status === 1 || order.status === 2" class="detail-actions">
                <button
                  v-if="order.status === 1"
                  type="button"
                  class="btn btn--primary"
                  :disabled="acting"
                  @click="pay"
                >
                  {{ acting ? 'Working…' : 'Pay now' }}
                </button>
                <button type="button" class="btn btn--quiet" :disabled="acting" @click="cancel">
                  Cancel order
                </button>
                <p v-if="order.status === 2" class="small muted" style="flex-basis: 100%">
                  The kitchen has the ticket and will accept it shortly.
                </p>
              </div>
            </section>
          </div>

          <div>
            <section class="panel">
              <div class="panel__head"><h3>Delivery</h3></div>
              <dl class="info-list">
                <div class="info-row">
                  <dt>Recipient</dt>
                  <dd>{{ order.consignee }}</dd>
                </div>
                <div class="info-row">
                  <dt>Phone</dt>
                  <dd>{{ order.phone }}</dd>
                </div>
                <div class="info-row">
                  <dt>Address</dt>
                  <dd>{{ order.address }}</dd>
                </div>
                <div class="info-row">
                  <dt>Tableware</dt>
                  <dd>{{ order.tablewareNumber }} {{ order.tablewareNumber === 1 ? 'set' : 'sets' }}</dd>
                </div>
                <div v-if="order.remark" class="info-row">
                  <dt>Remark</dt>
                  <dd>{{ order.remark }}</dd>
                </div>
              </dl>
            </section>

            <section class="panel">
              <div class="panel__head"><h3>Payment</h3></div>
              <dl class="info-list">
                <div class="info-row">
                  <dt>Status</dt>
                  <dd>{{ payLabel }}</dd>
                </div>
                <div class="info-row">
                  <dt>Paid at</dt>
                  <dd>{{ formatTime(order.checkoutTime) }}</dd>
                </div>
                <div class="info-row">
                  <dt>Order number</dt>
                  <dd class="mono">{{ order.number }}</dd>
                </div>
              </dl>
            </section>
          </div>
        </div>
      </template>

      <EmptyState
        v-else
        title="Order not found"
        description="It may belong to another account, or it no longer exists."
      >
        <template #actions>
          <router-link to="/orders" class="btn btn--primary">Back to your orders</router-link>
        </template>
      </EmptyState>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import StatusTag from '@/components/StatusTag.vue'
import { cancelOrder, getOrder, payOrder } from '@/api/user'
import { promptDialog } from '@/utils/dialog'
import { formatTime, money, plural } from '@/utils/format'
import { dishPhoto } from '@/utils/photos'
import { toast } from '@/utils/toast'

const route = useRoute()
const order = ref(null)
const loading = ref(true)
const acting = ref(false)

const steps = ['Placed', 'Paid', 'Accepted', 'On the road', 'Completed']

const timelineActive = computed(() => {
  if (!order.value || order.value.status === 6) return -1
  return Math.min(order.value.status, 5) - 1
})

const itemsTotal = computed(() =>
  (order.value?.items || []).reduce((sum, item) => sum + Number(item.subtotal || 0), 0)
)

const payLabel = computed(() => {
  if (!order.value) return ''
  if (order.value.payStatus === 1) return 'Paid'
  if (order.value.payStatus === 2) return 'Refunded'
  return 'Unpaid'
})

onMounted(load)

async function load() {
  loading.value = true
  try {
    order.value = await getOrder(route.params.id)
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

async function pay() {
  acting.value = true
  try {
    await payOrder(order.value.id)
    toast.success('Payment complete')
    await load()
  } catch {
    /* reported by the request layer */
  } finally {
    acting.value = false
  }
}

async function cancel() {
  const reason = await promptDialog({
    title: 'Cancel this order?',
    message:
      'Before the kitchen accepts it, cancelling puts the stock back immediately. After that, the kitchen has to decide.',
    value: 'Cancelled by customer',
    confirmText: 'Cancel order',
    cancelText: 'Keep it',
    danger: true
  })
  if (reason === null) return
  acting.value = true
  try {
    await cancelOrder(order.value.id, reason.trim() || 'Cancelled by customer')
    toast.success('Order cancelled')
    await load()
  } catch {
    /* reported by the request layer */
  } finally {
    acting.value = false
  }
}
</script>

<style scoped>
.detail-totals {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
  font-size: 13px;
  color: var(--muted);
}

.detail-totals > div {
  display: flex;
  justify-content: space-between;
}

.detail-totals__grand {
  align-items: baseline;
  margin-top: 6px;
  padding-top: 10px;
  border-top: 1px solid var(--line-strong);
  color: var(--ink);
}

.detail-totals__grand strong {
  font-family: var(--font-display);
  font-size: 27px;
  font-weight: 600;
}
</style>
