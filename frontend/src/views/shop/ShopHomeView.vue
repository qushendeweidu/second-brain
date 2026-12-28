<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Icon } from '@iconify/vue'
import UserLayout from '@/components/UserLayout.vue'
import GoodsCard from '@/components/GoodsCard.vue'
import BuyGoodsDialog from '@/components/BuyGoodsDialog.vue'
import * as api from '@/api'
import { useUserStore } from '@/stores/user'
import type { GoodsVO } from '@/types'

/** 每页条数，与后端 1~100 的限制兼容 */
const PAGE_SIZE = 12

const store = useUserStore()

const keyword = ref('')
/** 已提交的关键词：翻页时沿用，避免输入框改动影响分页结果 */
const appliedKeyword = ref('')
const list = ref<GoodsVO[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const loadingMore = ref(false)
const failed = ref(false)
/** 首屏骨架屏占位数量 */
const skeletons = Array.from({ length: 8 }, (_, i) => i)

const hasMore = computed(() => list.value.length < total.value)

/**
 * 判断当前用户能否维护该商品的图片。
 * @param goods 商品
 * @returns 卖家本人或管理员为 true
 */
function canManage(goods: GoodsVO): boolean {
  return store.isAdmin || store.userId === goods.sellerUserId
}

/** 是否存在当前用户可维护的商品，用于显示操作提示 */
const hasManageable = computed(() => list.value.some(canManage))

/** 下单弹窗状态 */
const buyOpen = ref(false)
const buyGoods = ref<GoodsVO | null>(null)

/**
 * 打开下单弹窗。
 * @param goods 目标商品
 */
function onBuy(goods: GoodsVO): void {
  buyGoods.value = goods
  buyOpen.value = true
}

/** 下单成功后刷新列表，同步最新库存 */
function onOrderDone(): void {
  fetchPage(true)
}

/**
 * 图片上传成功后就地更新列表里的商品图片，避免整页刷新。
 * @param payload 商品 id 与新的图片对象名
 */
function onImageUploaded(payload: { id: string; image: string }): void {
  const target = list.value.find((item) => item.id === payload.id)
  if (target) target.image = payload.image
}

/**
 * 拉取商品分页数据。
 * @param reset true 表示重置列表（首屏或重新搜索），false 表示追加下一页
 */
async function fetchPage(reset: boolean): Promise<void> {
  if (reset) {
    loading.value = true
    failed.value = false
  } else {
    loadingMore.value = true
  }
  try {
    const res = await api.listGoods({
      name: appliedKeyword.value || undefined,
      pageDTO: { pageNum: reset ? 1 : page.value + 1, pageSize: PAGE_SIZE },
    })
    list.value = reset ? res.records : [...list.value, ...res.records]
    page.value = res.pageNum
    total.value = res.total
  } catch {
    // 错误提示由请求拦截器统一弹出，这里只处理页面状态
    if (reset) {
      list.value = []
      total.value = 0
      failed.value = true
    }
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/** 提交搜索：回到第一页并重新加载 */
function onSearch(): void {
  appliedKeyword.value = keyword.value.trim()
  fetchPage(true)
}

/** 加载下一页 */
function loadMore(): void {
  if (loadingMore.value || !hasMore.value) return
  fetchPage(false)
}

onMounted(() => fetchPage(true))
</script>

<template>
  <UserLayout>
    <!-- Hero：渐变光斑 + 搜索 -->
    <section class="relative overflow-hidden">
      <div class="pointer-events-none absolute inset-0" aria-hidden="true">
        <div class="float-slow absolute -left-24 top-[-6rem] size-80 rounded-full bg-accent/20 blur-3xl"></div>
        <div class="float-slow absolute -right-16 top-4 size-72 rounded-full bg-heart/10 blur-3xl [animation-delay:-3s]"></div>
        <div class="absolute inset-x-0 bottom-0 h-24 bg-linear-to-b from-transparent to-paper"></div>
      </div>

      <div class="relative mx-auto w-full max-w-7xl px-4 pb-14 pt-14 sm:px-6 sm:pt-20 lg:px-8">
        <p class="pop-in inline-flex items-center gap-2 rounded-pill border border-line bg-card/80 px-3 py-1.5 text-xs font-medium text-ink-soft backdrop-blur">
          <span class="size-1.5 rounded-full bg-heart"></span>
          今日上新 · 共 {{ total }} 件好物在售
        </p>

        <h1 class="reveal mt-5 max-w-2xl font-display text-[34px] font-semibold leading-[1.18] tracking-tight text-ink sm:text-[46px]">
          好物不贵，<br class="hidden sm:block" />
          <span class="text-accent">人人都能逛。</span>
        </h1>
        <p class="reveal mt-4 max-w-xl text-[15px] leading-7 text-ink-soft" style="--i: 1">
          在大众商城挑一件合心意的东西，价格实在，卖家也实在。
        </p>

        <form class="reveal mt-8 flex max-w-xl items-center gap-2 rounded-2xl bg-card p-1.5 shadow-soft" style="--i: 2" @submit.prevent="onSearch">
          <Icon icon="lucide:search" class="ml-3 size-5 shrink-0 text-ink-mute" aria-hidden="true" />
          <input
            v-model="keyword"
            type="search"
            maxlength="255"
            class="min-w-0 flex-1 bg-transparent px-1 py-2 text-[15px] text-ink outline-none placeholder:text-ink-mute"
            placeholder="搜一搜想要的东西"
            aria-label="搜索商品"
          />
          <button type="submit" class="btn btn-primary shrink-0 !py-2">搜索</button>
        </form>
      </div>
    </section>

    <!-- 商品列表 -->
    <section class="mx-auto w-full max-w-7xl px-4 pb-12 sm:px-6 lg:px-8">
      <div class="mb-5 flex flex-wrap items-end justify-between gap-2">
        <div>
          <h2 class="font-display text-[22px] font-semibold text-ink">精选好物</h2>
          <p class="mt-1 text-sm text-ink-mute">
            <template v-if="appliedKeyword">“{{ appliedKeyword }}” 的搜索结果</template>
            <template v-else>来自不同卖家的在售商品</template>
          </p>
          <p v-if="hasManageable" class="mt-1.5 flex items-center gap-1 text-xs text-accent-strong">
            <Icon icon="lucide:image-up" class="size-3.5" aria-hidden="true" />
            你的商品可悬停卡片直接更换图片
          </p>
        </div>
        <p v-if="!loading && list.length" class="text-sm text-ink-mute">已展示 {{ list.length }} / {{ total }}</p>
      </div>

      <!-- 首屏骨架 -->
      <div v-if="loading" class="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        <div v-for="n in skeletons" :key="n" class="surface overflow-hidden p-0">
          <div class="skeleton aspect-[4/3] rounded-none"></div>
          <div class="space-y-3 p-4">
            <div class="skeleton h-4 w-2/3"></div>
            <div class="skeleton h-3 w-full"></div>
            <div class="skeleton h-6 w-1/3"></div>
          </div>
        </div>
      </div>

      <!-- 加载失败 -->
      <div v-else-if="failed" class="surface flex flex-col items-center gap-3 px-6 py-16 text-center">
        <Icon icon="lucide:cloud-off" class="size-10 text-ink-mute" aria-hidden="true" />
        <p class="font-display text-lg text-ink">商品加载失败</p>
        <p class="text-sm text-ink-mute">请确认后端服务已启动，然后重试</p>
        <button type="button" class="btn btn-ghost mt-2" @click="fetchPage(true)">
          <Icon icon="lucide:refresh-cw" class="size-4" aria-hidden="true" />重试
        </button>
      </div>

      <!-- 空状态 -->
      <div v-else-if="!list.length" class="surface flex flex-col items-center gap-3 px-6 py-16 text-center">
        <span class="grid size-14 place-items-center rounded-full bg-accent-soft">
          <Icon icon="lucide:package-search" class="size-7 text-accent" aria-hidden="true" />
        </span>
        <p class="font-display text-lg text-ink">{{ appliedKeyword ? '没有找到相关商品' : '还没有商品上架' }}</p>
        <p class="text-sm text-ink-mute">
          {{ appliedKeyword ? '换个关键词再试试' : '第一位卖家上架后，这里就会热闹起来' }}
        </p>
        <button v-if="appliedKeyword" type="button" class="btn btn-ghost mt-2" @click="keyword = ''; onSearch()">
          清空搜索
        </button>
      </div>

      <!-- 商品网格 -->
      <template v-else>
        <div class="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          <GoodsCard
            v-for="(item, i) in list"
            :key="item.id"
            :goods="item"
            :index="i"
            :editable="canManage(item)"
            @uploaded="onImageUploaded"
            @buy="onBuy"
          />
        </div>

        <div class="mt-9 flex justify-center">
          <button v-if="hasMore" type="button" class="btn btn-ghost min-w-40" :disabled="loadingMore" @click="loadMore">
            <Icon v-if="loadingMore" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />
            {{ loadingMore ? '加载中…' : '加载更多' }}
          </button>
          <p v-else class="flex items-center gap-2 text-sm text-ink-mute">
            <span class="h-px w-8 bg-line"></span>已经到底啦<span class="h-px w-8 bg-line"></span>
          </p>
        </div>
      </template>
    </section>

    <BuyGoodsDialog v-model="buyOpen" :goods="buyGoods" @done="onOrderDone" />
  </UserLayout>
</template>
