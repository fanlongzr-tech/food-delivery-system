<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Order board</h1>
        <p class="console-head__sub">Tickets move left to right: accept, cook, hand over, complete.</p>
      </div>
      <div class="console-head__actions">
        <span class="live-dot" :class="{ 'is-live': sseState === 'live' }">
          {{ sseState === 'live' ? 'Live' : 'Connecting' }}
        </span>
        <button type="button" class="btn btn--quiet btn--small" :disabled="loading" @click="load">
          Refresh
        </button>
      </div>
    </div>

    <div class="board-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        class="board-tab"
        :class="{ 'is-active': active === tab.value }"
        @click="changeTab(tab.value)"
      >
        {{ tab.label }}
        <em v-if="counts[tab.value] !== undefined">{{ counts[tab.value] }}</em>
      </button>
    </div>

    <PageSkeleton v-if="loading && !orders.length" :count="4" />

    <template v-else>
      <div v-if="orders.length">
        <div v-if="!isMobile" class="table-wrap">
          <table class="data">
            <thead>
              <tr>
                <th>Order</th>
                <th>Customer</th>
                <th class="num">Amount</th>
                <th>Placed</th>
                <th>Status</th>
                <th style="text-align: right">Actions</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="order in orders" :key="order.id">
                <td>
                  <button type="button" class="order-link" @click="openDetail(order)">
                    {{ order.number }}
                  </button>
                </td>
                <td>{{ order.consignee }}</td>
                <td class="num money">{{ money(order.amount) }}</td>
                <td class="micro muted">{{ formatTime(order.orderTime) }}</td>
                <td><StatusTag :status="order.status" /></td>
                <td>
                  <div class="row-actions">
                    <button
                      v-if="order.status === 2"
                      type="button"
                      :disabled="actingId === order.id"
                      @click="accept(order)"
                    >
                      Accept
                    </button>
                    <button
                      v-if="order.status === 2"
                      type="button"
                      :disabled="actingId === order.id"
                      @click="reject(order)"
                    >
                      Reject
                    </button>
                    <button
                      v-if="order.status === 3"
                      type="button"
                      :disabled="actingId === order.id"
                      @click="deliver(order)"
                    >
                      Hand to rider
                    </button>
                    <button
                      v-if="order.status === 4"
                      type="button"
                      :disabled="actingId === order.id"
                      @click="complete(order)"
                    >
                      Complete
                    </button>
                    <button type="button" @click="openDetail(order)">Detail</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-else class="board-cards">
          <article v-for="order in orders" :key="order.id" class="board-card">
            <div class="board-card__head">
              <button type="button" class="order-link" @click="openDetail(order)">
                {{ order.number }}
              </button>
              <StatusTag :status="order.status" />
            </div>
            <div class="board-card__meta">
              <span>{{ order.consignee }}</span>
              <span>{{ formatTime(order.orderTime) }}</span>
              <span class="money">{{ money(order.amount) }}</span>
            </div>
            <div class="board-card__actions">
              <button
                v-if="order.status === 2"
                type="button"
                class="btn btn--primary btn--small"
                :disabled="actingId === order.id"
                @click="accept(order)"
              >
                Accept
              </button>
              <button
                v-if="order.status === 2"
                type="button"
                class="btn btn--quiet btn--small"
                :disabled="actingId === order.id"
                @click="reject(order)"
              >
                Reject
              </button>
              <button
                v-if="order.status === 3"
                type="button"
                class="btn btn--primary btn--small"
                :disabled="actingId === order.id"
                @click="deliver(order)"
              >
                Hand to rider
              </button>
              <button
                v-if="order.status === 4"
                type="button"
                class="btn btn--primary btn--small"
                :disabled="actingId === order.id"
                @click="complete(order)"
              >
                Complete
              </button>
              <button type="button" class="btn btn--quiet btn--small" @click="openDetail(order)">
                Detail
              </button>
            </div>
          </article>
        </div>
      </div>

      <p v-else class="console-empty">
        No orders in this tab. New paid tickets arrive here on their own.
      </p>
    </template>

    <AppDrawer v-model="drawer.visible" title="Ticket" eyebrow="Order detail">
      <div v-if="drawer.loading" class="skeleton skeleton-line" style="width: 70%"></div>

      <template v-else-if="drawer.order">
        <div class="drawer__section">
          <div class="drawer__line">
            <strong class="mono">{{ drawer.order.number }}</strong>
            <span class="spacer"></span>
            <StatusTag :status="drawer.order.status" />
          </div>
          <p class="micro muted">Placed {{ formatTime(drawer.order.orderTime) }}</p>
        </div>

        <div class="drawer__section">
          <h4>Customer</h4>
          <div class="drawer__line">{{ drawer.order.consignee }} · {{ drawer.order.phone }}</div>
          <p class="small muted" style="line-height: 1.5">{{ drawer.order.address }}</p>
          <p v-if="drawer.order.remark" class="small" style="margin-top: 8px">
            <span class="muted">Remark:</span> {{ drawer.order.remark }}
          </p>
          <p class="micro muted" style="margin-top: 6px">
            Tableware: {{ drawer.order.tablewareNumber }} {{ drawer.order.tablewareNumber === 1 ? 'set' : 'sets' }}
          </p>
        </div>

        <div class="drawer__section">
          <h4>Items</h4>
          <div v-for="item in drawer.order.items" :key="item.id" class="drawer__line">
            <span style="flex: 1">
              {{ item.name }}
              <span class="muted micro">{{ item.dishFlavor ? `· ${item.dishFlavor}` : '' }} × {{ item.number }}</span>
            </span>
            <span class="money">{{ money(item.subtotal) }}</span>
          </div>
          <div class="drawer__total">
            <span>Total</span>
            <strong>{{ money(drawer.order.amount) }}</strong>
          </div>
        </div>

        <div class="drawer__section" style="border-bottom: 0">
          <div class="row" style="flex-wrap: wrap">
            <button
              v-if="drawer.order.status === 2"
              type="button"
              class="btn btn--primary btn--small"
              :disabled="actingId === drawer.order.id"
              @click="accept(drawer.order)"
            >
              Accept
            </button>
            <button
              v-if="drawer.order.status === 2"
              type="button"
              class="btn btn--quiet btn--small"
              :disabled="actingId === drawer.order.id"
              @click="reject(drawer.order)"
            >
              Reject
            </button>
            <button
              v-if="drawer.order.status === 3"
              type="button"
              class="btn btn--primary btn--small"
              :disabled="actingId === drawer.order.id"
              @click="deliver(drawer.order)"
            >
              Hand to rider
            </button>
            <button
              v-if="drawer.order.status === 4"
              type="button"
              class="btn btn--primary btn--small"
              :disabled="actingId === drawer.order.id"
              @click="complete(drawer.order)"
            >
              Complete
            </button>
          </div>
        </div>
      </template>
    </AppDrawer>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import AppDrawer from '@/components/AppDrawer.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import StatusTag from '@/components/StatusTag.vue'
import {
  acceptOrder,
  completeOrder,
  deliverOrder,
  getAdminOrder,
  getBoard,
  rejectOrder
} from '@/api/admin'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/auth'
import { promptDialog } from '@/utils/dialog'
import { formatTime, money } from '@/utils/format'
import { toast } from '@/utils/toast'

const { isMobile } = useViewport()
const auth = useAuthStore()

const tabs = [
  { value: 2, label: 'New' },
  { value: 3, label: 'Preparing' },
  { value: 4, label: 'Delivering' },
  { value: 5, label: 'Completed' },
  { value: 6, label: 'Cancelled' },
  { value: 'all', label: 'All' }
]

const counts = ref({})
const active = ref(2)
const orders = ref([])
const loading = ref(false)
const pendingReload = ref(false)
const actingId = ref(null)
const sseState = ref('connecting')
const drawer = reactive({ visible: false, loading: false, order: null })

let source = null

onMounted(() => {
  load()
  connectStream()
})

onUnmounted(() => {
  if (source) source.close()
})

function connectStream() {
  const token = encodeURIComponent(auth.token)
  source = new EventSource(`/api/admin/orders/stream?token=${token}`)
  source.onopen = () => {
    sseState.value = 'live'
  }
  source.onerror = () => {
    sseState.value = 'connecting'
  }
  source.addEventListener('orders-changed', () => load())
}

function changeTab(value) {
  active.value = value
  load()
}

async function load() {
  if (loading.value) {
    pendingReload.value = true
    return
  }
  loading.value = true
  try {
    const rows = await getBoard({
      status: active.value === 'all' ? undefined : Number(active.value),
      size: 100
    })
    orders.value = rows
    const next = { ...counts.value }
    next[active.value] = rows.length
    counts.value = next
  } catch {
    /* reported by the request layer */
  } finally {
    loading.value = false
    if (pendingReload.value) {
      pendingReload.value = false
      load()
    }
  }
}

async function openDetail(row) {
  drawer.visible = true
  drawer.loading = true
  drawer.order = null
  try {
    drawer.order = await getAdminOrder(row.id)
  } catch {
    drawer.visible = false
  } finally {
    drawer.loading = false
  }
}

async function act(row, action, message) {
  if (actingId.value) return
  actingId.value = row.id
  try {
    await action()
    toast.success(message)
    await load()
    if (drawer.visible) drawer.order = await getAdminOrder(row.id)
  } catch {
    /* reported by the request layer */
  } finally {
    actingId.value = null
  }
}

function accept(row) {
  act(row, () => acceptOrder(row.id), 'Ticket accepted')
}

function deliver(row) {
  act(row, () => deliverOrder(row.id), 'Handed to the rider')
}

function complete(row) {
  act(row, () => completeOrder(row.id), 'Order completed')
}

async function reject(row) {
  const reason = await promptDialog({
    title: 'Reject this ticket?',
    message: 'The customer sees the reason. Stock is returned and the payment refunded.',
    placeholder: 'Why is the kitchen rejecting it?',
    confirmText: 'Reject ticket',
    cancelText: 'Keep it',
    required: true,
    danger: true
  })
  if (reason === null) return
  await act(row, () => rejectOrder(row.id, reason.trim()), 'Ticket rejected · stock and payment returned')
}
</script>

<style scoped>
.order-link {
  font-family: var(--font-mono);
  font-size: 12.5px;
  color: var(--ink);
  text-align: left;
  border-bottom: 1px solid transparent;
}

.order-link:hover {
  border-bottom-color: var(--line-strong);
}

.board-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.board-card {
  background: var(--card);
  border: 1px solid var(--line);
  padding: 14px;
}

.board-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.board-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 14px;
  margin: 8px 0 12px;
  font-size: 12px;
  color: var(--muted);
}

.board-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
