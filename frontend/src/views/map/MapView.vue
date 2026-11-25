<script setup lang="ts">
import { computed, ref } from 'vue'
import { Icon } from '@iconify/vue'
import * as api from '@/api'

/** 高德 regeo 返回结构，仅声明本页用到的字段 */
interface AmapRegeo {
  status: string
  info?: string
  infocode?: string
  regeocode?: {
    formatted_address?: string
    addressComponent?: {
      province?: string | string[]
      city?: string | string[]
      district?: string | string[]
      township?: string | string[]
      adcode?: string
      citycode?: string
      streetNumber?: {
        street?: string | string[]
        number?: string | string[]
      }
    }
  }
}

/** 页面状态：idle 未开始，locating 定位中，loading 请求中，success 成功，error 失败 */
type PageState = 'idle' | 'locating' | 'loading' | 'success' | 'error'

const state = ref<PageState>('idle')
const coords = ref<{ longitude: number; latitude: number } | null>(null)
const accuracy = ref(0)
const regeo = ref<AmapRegeo | null>(null)
const rawJson = ref('')
const errorMsg = ref('')
const showRaw = ref(false)

/** 定位或请求进行中，用于禁用按钮 */
const busy = computed(() => state.value === 'locating' || state.value === 'loading')

/**
 * 高德在无数据时返回空数组而非空字符串，这里统一转成字符串。
 * @param value 字段原值
 * @returns 可直接展示的字符串
 */
function text(value: string | string[] | undefined): string {
  if (!value) return ''
  return Array.isArray(value) ? value.filter(Boolean).join('') : value
}

/** 省市区拼接结果 */
const region = computed(() => {
  const c = regeo.value?.regeocode?.addressComponent
  if (!c) return ''
  return [text(c.province), text(c.city), text(c.district)].filter(Boolean).join(' · ')
})

/** 地址详情行，供模板遍历 */
const detailRows = computed(() => {
  const c = regeo.value?.regeocode?.addressComponent
  if (!c) return []
  const street = c.streetNumber ? `${text(c.streetNumber.street)}${text(c.streetNumber.number)}` : ''
  return [
    { label: '省份', value: text(c.province) },
    { label: '城市', value: text(c.city) },
    { label: '区县', value: text(c.district) },
    { label: '乡镇/街道', value: text(c.township) },
    { label: '门牌', value: street },
    { label: '行政区划编码', value: c.adcode ?? '' },
  ]
})

/**
 * 获取浏览器当前定位，经纬度裁剪到 6 位小数以匹配后端 @Digits 校验。
 * @returns 经纬度与定位精度（米）
 */
function getPosition(): Promise<{ longitude: number; latitude: number; accuracy: number }> {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('当前浏览器不支持定位'))
      return
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        resolve({
          longitude: Number(pos.coords.longitude.toFixed(6)),
          latitude: Number(pos.coords.latitude.toFixed(6)),
          accuracy: Math.round(pos.coords.accuracy),
        })
      },
      (err) => {
        const messages: Record<number, string> = {
          1: '定位权限被拒绝，请在浏览器地址栏左侧允许定位',
          2: '无法获取当前位置，请检查系统定位服务是否开启',
          3: '定位超时，请重试',
        }
        reject(new Error(messages[err.code] ?? '定位失败'))
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 },
    )
  })
}

/**
 * 串联「浏览器定位 → 后端代理高德 → 解析地址」的完整流程。
 */
async function locate(): Promise<void> {
  state.value = 'locating'
  errorMsg.value = ''
  regeo.value = null
  rawJson.value = ''
  try {
    const pos = await getPosition()
    coords.value = { longitude: pos.longitude, latitude: pos.latitude }
    accuracy.value = pos.accuracy
    state.value = 'loading'
    const body = await api.getLocation({ longitude: pos.longitude, latitude: pos.latitude })
    rawJson.value = body
    const parsed = JSON.parse(body) as AmapRegeo
    if (parsed.status !== '1') {
      throw new Error(parsed.info || `高德返回异常（${parsed.infocode ?? '未知'}）`)
    }
    regeo.value = parsed
    state.value = 'success'
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '定位失败'
    state.value = 'error'
  }
}
</script>

<template>
  <div class="min-h-screen px-4 py-10 sm:px-6 sm:py-14">
    <div class="mx-auto w-full max-w-2xl space-y-5">
      <header class="reveal">
        <p class="inline-flex items-center gap-2 rounded-pill border border-line bg-card px-3 py-1 text-xs font-medium text-ink-mute">
          <span class="size-1.5 rounded-full bg-heart"></span>
          临时调试页
        </p>
        <h1 class="mt-4 font-display text-3xl font-semibold tracking-tight text-ink">定位测试</h1>
        <p class="mt-2 text-sm leading-6 text-ink-soft">
          浏览器获取经纬度，经后端 <code class="rounded bg-accent-soft px-1.5 py-0.5 font-mono text-xs text-accent-strong">/map/getLocation</code>
          代理高德 regeo 接口，反查所在地址。
        </p>
      </header>

      <section class="surface reveal p-6" style="--i: 1">
        <button type="button" class="btn btn-primary w-full sm:w-auto" :disabled="busy" @click="locate">
          <Icon v-if="busy" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />
          <Icon v-else icon="lucide:locate-fixed" class="size-4" aria-hidden="true" />
          {{ state === 'locating' ? '正在定位…' : state === 'loading' ? '正在反查地址…' : '获取当前位置' }}
        </button>

        <p v-if="coords" class="mt-4 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-ink-soft">
          <span>经度 <b class="font-mono text-ink">{{ coords.longitude }}</b></span>
          <span>纬度 <b class="font-mono text-ink">{{ coords.latitude }}</b></span>
          <span v-if="accuracy">精度 ±{{ accuracy }} 米</span>
        </p>

        <p class="mt-4 text-xs leading-5 text-ink-mute">
          提示：浏览器定位需要授权，且只在 HTTPS 或 localhost / 127.0.0.1 下可用。
        </p>

        <p v-if="state === 'error'" class="mt-4 flex items-start gap-2 rounded-xl bg-danger/5 px-3 py-2.5 text-sm text-danger">
          <Icon icon="lucide:circle-alert" class="mt-0.5 size-4 shrink-0" aria-hidden="true" />
          {{ errorMsg }}
        </p>
      </section>

      <section v-if="regeo?.regeocode" class="surface pop-in p-6">
        <p class="text-xs font-medium tracking-wide text-ink-mute">当前地址</p>
        <p class="mt-2 font-display text-[22px] leading-8 text-ink">
          {{ regeo.regeocode.formatted_address || '高德未返回格式化地址' }}
        </p>
        <p v-if="region" class="mt-1 text-sm text-ink-soft">{{ region }}</p>

        <dl class="mt-5 grid grid-cols-1 gap-x-6 gap-y-3 sm:grid-cols-2">
          <div
            v-for="row in detailRows"
            :key="row.label"
            class="flex items-baseline justify-between gap-3 border-b border-line/70 pb-2"
          >
            <dt class="shrink-0 text-xs text-ink-mute">{{ row.label }}</dt>
            <dd class="truncate text-sm text-ink">{{ row.value || '—' }}</dd>
          </div>
        </dl>

        <button type="button" class="btn btn-ghost mt-5 !py-2 text-sm" @click="showRaw = !showRaw">
          <Icon :icon="showRaw ? 'lucide:chevron-up' : 'lucide:chevron-down'" class="size-4" aria-hidden="true" />
          {{ showRaw ? '收起原始 JSON' : '查看原始 JSON' }}
        </button>
        <pre
          v-if="showRaw"
          class="mt-3 max-h-80 overflow-auto rounded-xl bg-ink p-4 text-xs leading-5 text-paper/90"
        ><code>{{ rawJson }}</code></pre>
      </section>
    </div>
  </div>
</template>
