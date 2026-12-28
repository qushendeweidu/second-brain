<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Icon } from '@iconify/vue'
import { createOrder, getAddresses } from '@/api'
import { useUserStore } from '@/stores/user'
import type { GoodsVO } from '@/types'
import { fileUrl } from '@/utils/request'
import { notify } from '@/utils/notify'

/**
 * 下单弹窗：展示商品、选择数量与收货地址（来自个人中心的地址列表），提交后扣减库存并生成待付款订单。
 */
const props = defineProps<{ goods: GoodsVO | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ done: [] }>()

const store = useUserStore()

const addresses = ref<string[]>([])
const loadingAddresses = ref(false)
const submitting = ref(false)
const quantity = ref(1)
const address = ref('')

/** 商品图片地址 */
const image = computed(() => fileUrl(props.goods?.image))
/** 可购买上限 */
const maxStock = computed(() => Math.max(0, props.goods?.stock ?? 0))
/** 合计金额 */
const total = computed(() => (Number(props.goods?.price ?? 0) * quantity.value).toFixed(2))

watch(visible, async (v) => {
  if (!v || !props.goods) return
  quantity.value = 1
  address.value = ''
  addresses.value = []
  loadingAddresses.value = true
  try {
    addresses.value = await getAddresses(store.userId)
    address.value = addresses.value[0] ?? ''
  } catch {
    addresses.value = []
  } finally {
    loadingAddresses.value = false
  }
})

/**
 * 加减购买数量，限制在 1 ~ 库存范围。
 * @param delta 变化量
 */
function step(delta: number): void {
  const next = quantity.value + delta
  if (next < 1 || next > maxStock.value) return
  quantity.value = next
}

/**
 * 提交下单，成功后关闭弹窗并通知父级刷新列表。
 */
async function onSubmit(): Promise<void> {
  if (!props.goods) return
  if (!address.value) {
    notify('请先选择收货地址', 'error')
    return
  }
  submitting.value = true
  try {
    await createOrder({ goodsId: props.goods.id, quantity: quantity.value, purchaserAddress: address.value })
    notify('下单成功，可在我的订单中查看', 'success')
    visible.value = false
    emit('done')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <Teleport to="body">
    <div
      v-if="visible && goods"
      class="fixed inset-0 z-50 grid place-items-center bg-ink/40 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="确认下单"
      @click.self="visible = false"
    >
      <div class="pop-in w-[min(92vw,440px)] rounded-xl border border-line bg-card p-6 shadow-xl">
        <div class="flex items-start justify-between gap-3">
          <h2 class="font-display text-lg">确认下单</h2>
          <button
            type="button"
            class="grid size-8 place-items-center rounded-full text-ink-mute transition-colors hover:bg-ink/5 hover:text-ink"
            aria-label="关闭"
            @click="visible = false"
          >
            <Icon icon="lucide:x" class="size-4" aria-hidden="true" />
          </button>
        </div>

        <div class="mt-4 flex items-center gap-3 rounded-lg border border-line bg-paper/60 p-3">
          <div class="size-16 shrink-0 overflow-hidden rounded-lg bg-accent-soft/60">
            <img v-if="image" :src="image" :alt="goods.name" class="size-full object-cover" />
            <div v-else class="grid size-full place-items-center">
              <Icon icon="lucide:shopping-bag" class="size-6 text-accent/40" aria-hidden="true" />
            </div>
          </div>
          <div class="min-w-0 flex-1">
            <p class="truncate text-sm font-semibold text-ink">{{ goods.name }}</p>
            <p class="mt-1 text-xs text-ink-mute">单价 ¥{{ Number(goods.price).toFixed(2) }} · 库存 {{ maxStock }}</p>
          </div>
        </div>

        <div class="mt-4 space-y-3">
          <div class="flex items-center justify-between gap-3">
            <span class="text-sm font-medium text-ink">购买数量</span>
            <div class="flex items-center gap-2">
              <button type="button" class="btn btn-ghost !px-3 !py-1.5 text-sm" :disabled="quantity <= 1" @click="step(-1)">−</button>
              <span class="w-10 text-center font-mono text-sm">{{ quantity }}</span>
              <button type="button" class="btn btn-ghost !px-3 !py-1.5 text-sm" :disabled="quantity >= maxStock" @click="step(1)">+</button>
            </div>
          </div>

          <div class="space-y-1.5">
            <label for="buy-address" class="text-sm font-medium text-ink">收货地址</label>
            <select v-if="addresses.length" id="buy-address" v-model="address" class="field">
              <option v-for="a in addresses" :key="a" :value="a">{{ a }}</option>
            </select>
            <p v-else-if="loadingAddresses" class="text-xs text-ink-mute">地址加载中…</p>
            <p v-else class="rounded-lg border border-dashed border-line px-3 py-3 text-xs text-ink-mute">
              还没有收货地址，请先到
              <RouterLink to="/me" class="text-accent underline underline-offset-2" @click="visible = false">个人中心</RouterLink>
              添加地址。
            </p>
          </div>
        </div>

        <div class="mt-6 flex items-center justify-between gap-3 border-t border-line pt-4">
          <p class="text-sm text-ink-soft">
            合计 <span class="font-display text-xl font-semibold text-accent">¥{{ total }}</span>
          </p>
          <div class="flex items-center gap-2">
            <button type="button" class="btn btn-ghost py-2 text-sm" :disabled="submitting" @click="visible = false">取消</button>
            <button
              type="button"
              class="btn btn-primary py-2 text-sm"
              :disabled="submitting || !addresses.length || maxStock <= 0"
              @click="onSubmit"
            >
              <Icon v-if="submitting" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />
              提交订单
            </button>
          </div>
        </div>
      </div>
    </div>
  </Teleport>
</template>
