<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Icon } from '@iconify/vue'
import {
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogOverlay,
  AlertDialogPortal,
  AlertDialogRoot,
  AlertDialogTitle,
} from 'radix-vue'
import UserLayout from '@/components/UserLayout.vue'
import { deleteOrder, getAddresses, getMyOrders, updateOrder } from '@/api'
import { useUserStore } from '@/stores/user'
import type { OrderStatus, OrderVO } from '@/types'
import { fileUrl } from '@/utils/request'
import { formatTime } from '@/utils/format'
import { notify } from '@/utils/notify'

const store = useUserStore()

const loading = ref(false)
const orders = ref<OrderVO[]>([])
const savedAddresses = ref<string[]>([])

/** 状态文案与配色 */
const STATUS_META: Record<OrderStatus, { text: string; cls: string }> = {
  0: { text: '待付款', cls: 'bg-accent-soft text-accent-strong' },
  1: { text: '已完成', cls: 'bg-ok/10 text-ok' },
  2: { text: '已取消', cls: 'bg-ink/5 text-ink-mute' },
}

/**
 * 获取订单状态展示信息。
 * @param status 交易状态
 * @returns 文案与样式类
 */
function statusMeta(status: OrderStatus): { text: string; cls: string } {
  return STATUS_META[status] ?? { text: '未知', cls: 'bg-ink/5 text-ink-mute' }
}

/** 拉取当前用户的订单与已保存地址 */
async function load(): Promise<void> {
  loading.value = true
  try {
    orders.value = await getMyOrders()
    savedAddresses.value = await getAddresses(store.userId).catch(() => [])
  } finally {
    loading.value = false
  }
}

/* ============ 编辑订单 ============ */

const editOpen = ref(false)
const saving = ref(false)
const editing = ref<OrderVO | null>(null)
const editForm = reactive({ address: '', status: 0 as OrderStatus })

/** 编辑弹窗中的地址选项：已保存地址 + 当前订单地址兜底 */
const editAddressOptions = computed(() => {
  const list = [...savedAddresses.value]
  const current = editing.value?.purchaserAddress
  if (current && !list.includes(current)) list.unshift(current)
  return list
})

/**
 * 打开编辑弹窗。
 * @param order 目标订单
 */
function openEdit(order: OrderVO): void {
  editing.value = order
  editForm.address = order.purchaserAddress ?? ''
  editForm.status = order.goodsStatus
  editOpen.value = true
}

/**
 * 保存订单修改（收货地址与交易状态）。
 */
async function onSaveEdit(): Promise<void> {
  if (!editing.value) return
  saving.value = true
  try {
    await updateOrder({
      id: editing.value.id,
      purchaserAddress: editForm.address || undefined,
      goodsStatus: editForm.status,
    })
    notify('订单已更新', 'success')
    editOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

/* ============ 取消 / 删除（二次确认） ============ */

const confirmOpen = ref(false)
const confirming = ref(false)
const confirmTitle = ref('')
const confirmText = ref('')
const confirmButton = ref('确认')
const confirmAction = ref<(() => Promise<void>) | null>(null)

/**
 * 打开二次确认弹窗。
 * @param options 标题、描述、按钮文案与确认后的动作
 */
function openConfirm(options: { title: string; text: string; button: string; action: () => Promise<void> }): void {
  confirmTitle.value = options.title
  confirmText.value = options.text
  confirmButton.value = options.button
  confirmAction.value = options.action
  confirmOpen.value = true
}

/**
 * 取消订单：状态改为已取消，后端回补库存。
 * @param order 目标订单
 */
function onCancelOrder(order: OrderVO): void {
  openConfirm({
    title: '取消这笔订单？',
    text: `取消后商品库存将回补，订单「${order.goodsName ?? order.goodsId}」不可恢复。`,
    button: '确认取消',
    action: async () => {
      await updateOrder({ id: order.id, goodsStatus: 2 })
      notify('订单已取消，库存已回补', 'success')
      await load()
    },
  })
}

/**
 * 删除订单（逻辑删除，不再展示）。
 * @param order 目标订单
 */
function onDeleteOrder(order: OrderVO): void {
  openConfirm({
    title: '删除这笔订单？',
    text: `订单「${order.goodsName ?? order.goodsId}」删除后不再显示在列表中。`,
    button: '确认删除',
    action: async () => {
      await deleteOrder(order.id)
      notify('订单已删除', 'success')
      await load()
    },
  })
}

/** 执行确认弹窗中的动作 */
async function onConfirm(): Promise<void> {
  if (!confirmAction.value) return
  confirming.value = true
  try {
    await confirmAction.value()
    confirmOpen.value = false
  } finally {
    confirming.value = false
    confirmAction.value = null
  }
}

onMounted(load)
</script>

<template>
  <UserLayout>
    <section class="mx-auto w-full max-w-5xl px-4 py-10 sm:px-6">
      <div class="mb-6 flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 class="font-display text-[26px] font-semibold text-ink">我的订单</h1>
          <p class="mt-1 text-sm text-ink-mute">这里展示你作为买家购买的全部商品订单</p>
        </div>
        <button type="button" class="btn btn-ghost py-2 text-sm" :disabled="loading" @click="load">
          <Icon :icon="loading ? 'lucide:loader-2' : 'lucide:refresh-cw'" :class="['size-4', loading && 'animate-spin']" aria-hidden="true" />
          刷新
        </button>
      </div>

      <!-- 加载中 -->
      <div v-if="loading && !orders.length" class="space-y-4">
        <div v-for="n in 3" :key="n" class="surface space-y-3 p-5">
          <div class="skeleton h-4 w-1/3"></div>
          <div class="skeleton h-16 w-full"></div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-else-if="!orders.length" class="surface flex flex-col items-center gap-3 px-6 py-16 text-center">
        <span class="grid size-14 place-items-center rounded-full bg-accent-soft">
          <Icon icon="lucide:receipt-text" class="size-7 text-accent" aria-hidden="true" />
        </span>
        <p class="font-display text-lg text-ink">还没有订单</p>
        <p class="text-sm text-ink-mute">去商城逛逛，挑一件合心意的东西吧</p>
        <RouterLink to="/shop" class="btn btn-primary mt-2 py-2 text-sm">去商城</RouterLink>
      </div>

      <!-- 订单列表 -->
      <div v-else class="space-y-4">
        <article v-for="(order, i) in orders" :key="order.id" class="surface reveal p-4 sm:p-5" :style="{ '--i': i }">
          <div class="flex flex-wrap items-center justify-between gap-2 border-b border-line pb-3">
            <p class="font-mono text-xs text-ink-mute">
              订单 #{{ order.id }} · {{ formatTime(order.createTime) }}
            </p>
            <span :class="['rounded-pill px-2.5 py-1 text-[11px] font-medium', statusMeta(order.goodsStatus).cls]">
              {{ statusMeta(order.goodsStatus).text }}
            </span>
          </div>

          <div class="mt-4 flex flex-wrap gap-4">
            <div class="size-20 shrink-0 overflow-hidden rounded-xl bg-accent-soft/60">
              <img v-if="order.goodsImage" :src="fileUrl(order.goodsImage)" :alt="order.goodsName ?? '商品'" class="size-full object-cover" />
              <div v-else class="grid size-full place-items-center">
                <Icon icon="lucide:shopping-bag" class="size-7 text-accent/40" aria-hidden="true" />
              </div>
            </div>

            <div class="min-w-0 flex-1 space-y-2">
              <div class="flex flex-wrap items-baseline justify-between gap-2">
                <h2 class="truncate font-display text-lg font-semibold text-ink">{{ order.goodsName ?? `商品 #${order.goodsId}` }}</h2>
                <p class="text-sm text-ink-soft">
                  单价 <span class="font-mono">¥{{ Number(order.unitPrice).toFixed(2) }}</span>
                  × <span class="font-mono">{{ order.quantity }}</span>
                  = <span class="font-display text-lg font-semibold text-accent">¥{{ (Number(order.unitPrice) * order.quantity).toFixed(2) }}</span>
                </p>
              </div>
              <dl class="grid gap-1.5 text-sm text-ink-soft sm:grid-cols-2">
                <div class="flex gap-1.5">
                  <dt class="shrink-0 text-ink-mute">收货地址：</dt>
                  <dd class="min-w-0 break-all">{{ order.purchaserAddress || '—' }}</dd>
                </div>
                <div class="flex gap-1.5">
                  <dt class="shrink-0 text-ink-mute">发货地址：</dt>
                  <dd class="min-w-0 break-all">{{ order.sellerAddress || '—' }}</dd>
                </div>
                <div class="flex gap-1.5">
                  <dt class="shrink-0 text-ink-mute">卖家：</dt>
                  <dd class="font-mono">用户 #{{ order.sellerUserId }}</dd>
                </div>
              </dl>
            </div>
          </div>

          <div class="mt-4 flex flex-wrap justify-end gap-2 border-t border-line pt-3">
            <button type="button" class="btn btn-ghost py-1.5 text-sm" @click="openEdit(order)">
              <Icon icon="lucide:pencil" class="size-3.5" aria-hidden="true" />编辑
            </button>
            <button v-if="order.goodsStatus !== 2" type="button" class="btn btn-ghost py-1.5 text-sm" @click="onCancelOrder(order)">
              <Icon icon="lucide:ban" class="size-3.5" aria-hidden="true" />取消订单
            </button>
            <button type="button" class="btn btn-danger py-1.5 text-sm" @click="onDeleteOrder(order)">
              <Icon icon="lucide:trash-2" class="size-3.5" aria-hidden="true" />删除
            </button>
          </div>
        </article>
      </div>
    </section>

    <!-- 编辑订单弹窗 -->
    <Teleport to="body">
      <div
        v-if="editOpen && editing"
        class="fixed inset-0 z-50 grid place-items-center bg-ink/40 p-4"
        role="dialog"
        aria-modal="true"
        aria-label="编辑订单"
        @click.self="editOpen = false"
      >
        <div class="pop-in w-[min(92vw,440px)] rounded-xl border border-line bg-card p-6 shadow-xl">
          <div class="flex items-start justify-between gap-3">
            <h2 class="font-display text-lg">编辑订单</h2>
            <button
              type="button"
              class="grid size-8 place-items-center rounded-full text-ink-mute transition-colors hover:bg-ink/5 hover:text-ink"
              aria-label="关闭"
              @click="editOpen = false"
            >
              <Icon icon="lucide:x" class="size-4" aria-hidden="true" />
            </button>
          </div>

          <div class="mt-4 space-y-4">
            <div class="space-y-1.5">
              <label for="order-address" class="text-sm font-medium text-ink">收货地址</label>
              <select id="order-address" v-model="editForm.address" class="field">
                <option v-for="a in editAddressOptions" :key="a" :value="a">{{ a }}</option>
              </select>
              <p class="text-xs text-ink-mute">只能从个人中心已保存的地址中选择</p>
            </div>
            <div class="space-y-1.5">
              <label for="order-status" class="text-sm font-medium text-ink">交易状态</label>
              <select id="order-status" v-model="editForm.status" class="field" :disabled="editing.goodsStatus === 2">
                <option :value="0">待付款</option>
                <option :value="1">已完成</option>
                <option :value="2">已取消</option>
              </select>
              <p class="text-xs text-ink-mute">
                {{ editing.goodsStatus === 2 ? '已取消的订单不可恢复' : '改为已取消时后端会回补商品库存' }}
              </p>
            </div>
          </div>

          <div class="mt-6 flex items-center justify-end gap-2 border-t border-line pt-4">
            <button type="button" class="btn btn-ghost py-2 text-sm" :disabled="saving" @click="editOpen = false">取消</button>
            <button type="button" class="btn btn-primary py-2 text-sm" :disabled="saving" @click="onSaveEdit">
              <Icon v-if="saving" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />
              保存
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <!-- 取消 / 删除确认弹窗 -->
    <AlertDialogRoot :open="confirmOpen" @update:open="confirmOpen = $event">
      <AlertDialogPortal>
        <AlertDialogOverlay class="fixed inset-0 z-50 bg-ink/40" />
        <AlertDialogContent class="fixed left-1/2 top-1/2 z-50 w-[min(92vw,420px)] -translate-x-1/2 -translate-y-1/2 rounded-xl border border-line bg-card p-6 shadow-xl outline-none">
          <AlertDialogTitle class="font-display text-lg">{{ confirmTitle }}</AlertDialogTitle>
          <AlertDialogDescription class="mt-2 text-sm text-ink-soft">{{ confirmText }}</AlertDialogDescription>
          <div class="mt-6 flex items-center justify-end gap-2">
            <AlertDialogCancel class="btn btn-ghost py-2 text-sm">取消</AlertDialogCancel>
            <button type="button" class="btn btn-danger py-2 text-sm" :disabled="confirming" @click="onConfirm">
              <Icon v-if="confirming" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />
              {{ confirmButton }}
            </button>
          </div>
        </AlertDialogContent>
      </AlertDialogPortal>
    </AlertDialogRoot>
  </UserLayout>
</template>
