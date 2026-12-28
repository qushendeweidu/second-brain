<script setup lang="ts">
import { computed, ref } from 'vue'
import { Icon } from '@iconify/vue'
import { uploadGoodsImage } from '@/api'
import type { GoodsVO } from '@/types'
import { fileUrl } from '@/utils/request'
import { notify } from '@/utils/notify'

/** 图片大小上限（与头像一致） */
const MAX_SIZE = 5 * 1024 * 1024

/**
 * 商品卡片：图片、名称、简介、价格与卖家。
 * 悬停上浮 + 图片轻微放大，入场按索引错峰。
 * 卖家本人或 ADMIN 可在卡片上直接更换图片。
 */
const props = withDefaults(
  defineProps<{
    goods: GoodsVO
    /** 列表内索引，用于错峰动画 */
    index: number
    /** 是否可更换图片（卖家本人或 ADMIN） */
    editable?: boolean
  }>(),
  { editable: false },
)

const emit = defineEmits<{
  /** 图片上传成功，回传新对象名供父级更新列表 */
  (e: 'uploaded', payload: { id: string; image: string }): void
  /** 点击立即购买，父级打开下单弹窗 */
  (e: 'buy', goods: GoodsVO): void
}>()

const uploading = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

/** 图片地址（后端存对象名，需要补 /file/ 前缀） */
const image = computed(() => fileUrl(props.goods.image))

/** 价格保留两位小数 */
const price = computed(() => Number(props.goods.price ?? 0).toFixed(2))

/** 售卖状态标签：下架优先，其次库存为 0 显示售罄 */
const saleBadge = computed(() => {
  if (props.goods.status === 0) return { text: '已下架', tone: 'text-ink-mute' }
  if ((props.goods.stock ?? 0) <= 0) return { text: '已售罄', tone: 'text-heart' }
  return { text: '在售', tone: 'text-accent-strong' }
})

/** 是否可下单：上架且有库存 */
const onSale = computed(() => props.goods.status === 1 && (props.goods.stock ?? 0) > 0)

/** 唤起文件选择 */
function pickImage(): void {
  if (uploading.value) return
  fileInput.value?.click()
}

/**
 * 选择图片后上传，成功后通知父级替换该商品的图片。
 * @param e input change 事件
 */
async function onFileChange(e: Event): Promise<void> {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) return notify('请选择图片文件', 'error')
  if (file.size > MAX_SIZE) return notify('图片不能超过 5MB', 'error')
  uploading.value = true
  try {
    const uploaded = await uploadGoodsImage(props.goods.id, file)
    emit('uploaded', { id: props.goods.id, image: uploaded })
    notify('商品图片已更新', 'success')
  } finally {
    uploading.value = false
  }
}
</script>

<template>
  <article
    class="reveal group surface flex flex-col overflow-hidden transition-all duration-300 hover:-translate-y-1.5 hover:shadow-lift"
    :style="{ '--i': index }"
  >
    <div class="relative aspect-[4/3] overflow-hidden bg-accent-soft/60">
      <img
        v-if="image"
        :src="image"
        :alt="goods.name"
        loading="lazy"
        class="size-full object-cover transition-transform duration-500 ease-out group-hover:scale-105"
      />
      <div v-else class="grid size-full place-items-center bg-linear-to-br from-accent-soft to-paper">
        <Icon icon="lucide:shopping-bag" class="size-10 text-accent/35" aria-hidden="true" />
      </div>
      <span
        :class="['absolute left-3 top-3 rounded-pill bg-card/85 px-2.5 py-1 text-[11px] font-medium backdrop-blur', saleBadge.tone]"
      >
        {{ saleBadge.text }}
      </span>

      <!-- 卖家/管理员：更换图片入口，移动端常显，桌面端悬停显现 -->
      <div
        v-if="editable"
        class="absolute inset-0 flex items-end justify-end bg-linear-to-t from-ink/40 via-transparent to-transparent transition-opacity duration-300 md:opacity-0 md:group-hover:opacity-100 md:focus-within:opacity-100"
      >
        <button
          type="button"
          class="m-3 flex items-center gap-1.5 rounded-pill bg-card/90 px-3 py-1.5 text-xs font-medium text-ink shadow-soft backdrop-blur transition-transform duration-200 hover:scale-105 disabled:opacity-60"
          :disabled="uploading"
          @click="pickImage"
        >
          <Icon
            :icon="uploading ? 'lucide:loader-2' : 'lucide:image-up'"
            :class="['size-3.5', uploading && 'animate-spin']"
            aria-hidden="true"
          />
          {{ uploading ? '上传中…' : '更换图片' }}
        </button>
        <input
          ref="fileInput"
          type="file"
          accept="image/*"
          class="sr-only"
          tabindex="-1"
          @change="onFileChange"
        />
      </div>

      <!-- 上传遮罩 -->
      <div
        v-if="uploading"
        class="absolute inset-0 grid place-items-center bg-card/55 backdrop-blur-sm"
        aria-live="polite"
      >
        <span class="flex items-center gap-2 rounded-pill bg-card px-3.5 py-2 text-xs font-medium text-ink shadow-soft">
          <Icon icon="lucide:loader-2" class="size-3.5 animate-spin" aria-hidden="true" />
          图片上传中…
        </span>
      </div>
    </div>

    <div class="flex flex-1 flex-col gap-2 p-4">
      <h3 class="line-clamp-1 font-display text-[17px] font-semibold text-ink">{{ goods.name }}</h3>
      <p class="line-clamp-2 min-h-10 text-[13px] leading-5 text-ink-mute">
        {{ goods.description || '卖家还没有写简介' }}
      </p>
      <div class="mt-auto flex items-end justify-between gap-2 pt-1">
        <p class="flex items-baseline gap-0.5 text-accent">
          <span class="text-xs font-medium">¥</span>
          <span class="font-display text-[22px] font-semibold leading-none">{{ price }}</span>
        </p>
        <span class="text-xs text-ink-mute">库存 {{ goods.stock ?? 0 }}</span>
        <!-- 卖家昵称：待商品详情页逻辑完善后，用 goods.sellerUserId 调 /user/profile/nickname/{userId} 展示 -->
      </div>
      <button type="button" class="btn btn-primary mt-1 w-full !py-2 text-sm" :disabled="!onSale" @click="emit('buy', goods)">
        {{ onSale ? '立即购买' : saleBadge.text }}
      </button>
    </div>
  </article>
</template>
