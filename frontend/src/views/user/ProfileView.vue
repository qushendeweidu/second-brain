<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Icon } from '@iconify/vue'
import {
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogOverlay,
  AlertDialogPortal,
  AlertDialogRoot,
  AlertDialogTitle,
  AlertDialogTrigger,
  AvatarFallback,
  AvatarImage,
  AvatarRoot,
  Label,
} from 'radix-vue'
import { addAddress, deleteAddress, getAddresses, getLocation, githubAuthorize, githubUnbind, updateProfile, uploadAvatar } from '@/api'
import BrandMark from '@/components/BrandMark.vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { useUserStore } from '@/stores/user'
import { fileUrl } from '@/utils/request'
import { notify } from '@/utils/notify'
import { formatTime } from '@/utils/format'

const store = useUserStore()
const router = useRouter()

const loading = ref(true)
const saving = ref(false)
const uploading = ref(false)
const ghLoading = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

const form = reactive({ nickName: '', email: '', phone: '', bio: '' })
const errors = reactive<Record<string, string>>({})

const profile = computed(() => store.profile)
const initial = computed(() => (profile.value?.nickName || 'U').slice(0, 1).toUpperCase())

/** 用资料填充表单 */
function fillForm(): void {
  form.nickName = profile.value?.nickName ?? ''
  form.email = profile.value?.email ?? ''
  form.phone = profile.value?.phone ?? ''
  form.bio = profile.value?.bio ?? ''
}

/** 加载本人资料 */
async function load(): Promise<void> {
  loading.value = true
  try {
    await store.fetchProfile()
    fillForm()
  } finally {
    loading.value = false
  }
}

/**
 * 表单校验（长度与邮箱格式）。
 * @returns 是否通过
 */
function validate(): boolean {
  Object.keys(errors).forEach((k) => delete errors[k])
  if (form.nickName.length > 255) errors.nickName = '昵称不超过 255 字'
  if (form.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) errors.email = '邮箱格式不正确'
  if (form.phone.length > 255) errors.phone = '电话不超过 255 字'
  if (form.bio.length > 255) errors.bio = '简介不超过 255 字'
  return Object.keys(errors).length === 0
}

/** 保存资料（后端仅更新非空字段） */
async function onSave(): Promise<void> {
  if (!validate()) return
  saving.value = true
  try {
    await updateProfile({ userId: store.userId, ...form })
    notify('资料已保存', 'success')
    // 后端只更新非空字段，本地按同样规则合并，省去一次重新拉取
    if (store.profile) {
      ;(['nickName', 'email', 'phone', 'bio'] as const).forEach((k) => {
        if (form[k]) store.profile![k] = form[k]
      })
    }
    fillForm()
  } finally {
    saving.value = false
  }
}

/**
 * 选择头像后上传（限制图片类型与 5MB）。
 * @param e input change 事件
 */
async function onAvatarChange(e: Event): Promise<void> {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) return notify('请选择图片文件', 'error')
  if (file.size > 5 * 1024 * 1024) return notify('图片不能超过 5MB', 'error')
  uploading.value = true
  try {
    // 接口已返回新头像地址，直接回填，省去一次 /user/profile/myself 请求
    const url = await uploadAvatar(store.userId, file)
    if (store.profile) store.profile.avatar = url
    notify('头像已更新', 'success')
  } finally {
    uploading.value = false
  }
}

/** 跳转 GitHub 授权页 */
async function onBindGithub(): Promise<void> {
  ghLoading.value = true
  try {
    const url = await githubAuthorize()
    window.location.href = url
  } catch (e) {
    notify((e as Error).message, 'error')
    ghLoading.value = false
  }
}

/** 解绑 GitHub */
async function onUnbindGithub(): Promise<void> {
  ghLoading.value = true
  try {
    await githubUnbind()
    notify('已解绑 GitHub', 'success')
  } finally {
    ghLoading.value = false
  }
}

/** 退出登录 */
function onLogout(): void {
  store.logout()
  router.replace('/login')
}

/* ============ 收货地址与地图 ============ */

/** 高德 JS API Key 与安全密钥，来自 frontend/.env.local */
const amapKey = import.meta.env.VITE_AMAP_JS_KEY as string | undefined
const amapSecurityCode = import.meta.env.VITE_AMAP_SECURITY_CODE as string | undefined

const addresses = ref<string[]>([])
const selectedAddress = ref('')
const pendingAddress = ref('')
/** 高德不返回单元/房号，由用户手动补充 */
const addressExtra = ref('')
const locating = ref(false)
const savingAddress = ref(false)
/** 最近一次定位的误差半径（米） */
const locationAccuracy = ref(0)
/** 右键待删除的地址 */
const deleteTarget = ref('')
const deleteOpen = ref(false)
const deleting = ref(false)
const mapError = ref('')
const mapEl = ref<HTMLDivElement | null>(null)
const mapInstance = ref<any>(null)
const markerInstance = ref<any>(null)
const geocoder = ref<any>(null)
/** 高德 AMap 命名空间，用于坐标转换 */
const amapInstance = ref<any>(null)

/**
 * 把地址组件字段统一成字符串（高德无数据时返回空数组）。
 * @param value 字段原值
 * @returns 字符串
 */
function pickText(value: string | string[] | undefined): string {
  if (!value) return ''
  return Array.isArray(value) ? value.filter(Boolean).join('') : value
}

/**
 * 从高德 regeo 结果中拼接完整地址。
 * formatted_address 一般只到街道门牌，这里补充小区、楼栋、门牌号和最近 POI。
 * @param regeocode 高德 regeocode 对象
 * @returns 完整地址字符串
 */
function buildAddress(regeocode: any): string {
  if (!regeocode) return ''
  const c = regeocode.addressComponent ?? {}
  const sn = c.streetNumber ?? {}
  const base = pickText(regeocode.formatted_address).trim()
  const details = [
    pickText(c.neighborhood?.name),
    pickText(c.building?.name),
    pickText(sn.number),
    pickText(regeocode.pois?.[0]?.name),
  ]
    .map((v) => v.trim())
    .filter(Boolean)
  const parts = base
    ? [base, ...details]
    : [
        pickText(c.province),
        pickText(c.city),
        pickText(c.district),
        pickText(c.township),
        pickText(sn.street),
        pickText(sn.number),
        ...details,
      ].filter(Boolean)
  // 去掉完全重复和被更长片段包含的短片段
  const result: string[] = []
  for (const p of parts) {
    if (result.some((r) => r.includes(p))) continue
    for (let i = result.length - 1; i >= 0; i -= 1) {
      if (p.includes(result[i])) result.splice(i, 1)
    }
    result.push(p)
  }
  return result.join(' ')
}

/** 加载当前用户的收货地址列表 */
async function loadAddresses(): Promise<void> {
  try {
    addresses.value = await getAddresses(store.userId)
    if (!selectedAddress.value && addresses.value.length) selectedAddress.value = addresses.value[0]
  } catch {
    addresses.value = []
  }
}

/** 初始化高德地图，未配置 Key 时只提示，不阻塞地址功能 */
async function initMap(): Promise<void> {
  if (!amapKey) {
    mapError.value = '未配置 VITE_AMAP_JS_KEY，地图暂不可用'
    return
  }
  try {
    const { default: AMapLoader } = await import('@amap/amap-jsapi-loader')
    if (amapSecurityCode) {
      ;(window as unknown as { _AMapSecurityConfig?: { securityJsCode: string } })._AMapSecurityConfig = {
        securityJsCode: amapSecurityCode,
      }
    }
    const AMap = await AMapLoader.load({ key: amapKey, version: '2.0', plugins: ['AMap.Geocoder'] })
    amapInstance.value = AMap
    if (!mapEl.value) return
    // 卫星影像 + 路网标注，细节比标准矢量底图更丰富
    const satellite = new AMap.TileLayer.Satellite()
    const roadNet = new AMap.TileLayer.RoadNet()
    mapInstance.value = new AMap.Map(mapEl.value, {
      zoom: 17,
      center: [116.397428, 39.90923],
      layers: [satellite, roadNet],
      viewMode: '2D',
    })
    markerInstance.value = new AMap.Marker({
      position: [116.397428, 39.90923],
      draggable: true,
      cursor: 'move',
    })
    markerInstance.value.setMap(mapInstance.value)
    markerInstance.value.on('dragend', (event: any) => {
      const lng = Number(event.lnglat.getLng().toFixed(6))
      const lat = Number(event.lnglat.getLat().toFixed(6))
      reverseGeocode(lng, lat, '已按拖动位置更新地址').catch((e) => notify((e as Error).message, 'error'))
    })
    geocoder.value = new AMap.Geocoder()
  } catch (e) {
    mapError.value = e instanceof Error ? e.message : '地图加载失败'
  }
}

/**
 * 把坐标渲染到地图中心并移动标记。
 * @param longitude 经度
 * @param latitude 纬度
 */
function renderMap(longitude: number, latitude: number): void {
  if (!mapInstance.value || !markerInstance.value) return
  markerInstance.value.setPosition([longitude, latitude])
  mapInstance.value.setCenter([longitude, latitude])
  mapInstance.value.setZoom(17)
}

/**
 * 浏览器定位：持续采样 8 秒取精度最高的一次，达到 10 米内立即结束。
 * @returns 经纬度与误差半径（米）
 */
function getBrowserPosition(): Promise<{ longitude: number; latitude: number; accuracy: number }> {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('当前浏览器不支持定位'))
      return
    }
    let best: GeolocationPosition | null = null
    let done = false
    let watchId = -1
    const finish = () => {
      if (done) return
      done = true
      if (watchId >= 0) navigator.geolocation.clearWatch(watchId)
      if (best) {
        resolve({
          longitude: Number(best.coords.longitude.toFixed(6)),
          latitude: Number(best.coords.latitude.toFixed(6)),
          accuracy: Math.round(best.coords.accuracy),
        })
      } else {
        reject(new Error('无法获取当前位置'))
      }
    }
    watchId = navigator.geolocation.watchPosition(
      (pos) => {
        if (!best || pos.coords.accuracy < best.coords.accuracy) best = pos
        if (pos.coords.accuracy <= 10) finish()
      },
      (err) => {
        if (best) return
        done = true
        if (watchId >= 0) navigator.geolocation.clearWatch(watchId)
        const messages: Record<number, string> = {
          1: '定位权限被拒绝，请在浏览器地址栏左侧允许定位',
          2: '无法获取当前位置，请检查系统定位服务是否开启',
          3: '定位超时，请重试',
        }
        reject(new Error(messages[err.code] ?? '定位失败'))
      },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 },
    )
    window.setTimeout(finish, 8000)
  })
}

/**
 * 把浏览器返回的 GPS(WGS-84)坐标转换成高德 GCJ-02 坐标。
 * 地图未加载或转换失败时退回原坐标，避免阻断地址反查。
 * @param longitude 经度
 * @param latitude 纬度
 * @returns 高德坐标系经纬度
 */
function convertGpsToAmap(longitude: number, latitude: number): Promise<{ longitude: number; latitude: number }> {
  return new Promise((resolve) => {
    if (!amapInstance.value?.convertFrom) {
      resolve({ longitude, latitude })
      return
    }
    amapInstance.value.convertFrom([longitude, latitude], 'gps', (status: string, result: any) => {
      const location = result?.locations?.[0]
      if (status !== 'complete' || !location) {
        resolve({ longitude, latitude })
        return
      }
      if (typeof location === 'string') {
        const [lng, lat] = location.split(',').map(Number)
        resolve({ longitude: Number(lng.toFixed(6)), latitude: Number(lat.toFixed(6)) })
        return
      }
      resolve({
        longitude: Number(location.getLng().toFixed(6)),
        latitude: Number(location.getLat().toFixed(6)),
      })
    })
  })
}

/**
 * 按坐标反查地址并写入待保存区
 * @param longitude 经度
 * @param latitude 纬度
 * @param successMessage 成功提示
 */
async function reverseGeocode(longitude: number, latitude: number, successMessage = '已获取当前位置，确认后保存'): Promise<void> {
  const body = await getLocation({ longitude, latitude })
  const parsed = JSON.parse(body) as { status: string; info?: string; regeocode?: unknown }
  if (parsed.status !== '1') throw new Error(parsed.info || '高德返回异常')
  const address = buildAddress(parsed.regeocode)
  if (!address) throw new Error('没有解析到地址')
  pendingAddress.value = address
  addressExtra.value = ''
  selectedAddress.value = ''
  notify(successMessage, 'success')
}

/** 获取当前位置并反查地址，只预览，不落库 */
async function onLocate(): Promise<void> {
  locating.value = true
  try {
    const pos = await getBrowserPosition()
    locationAccuracy.value = pos.accuracy
    // 浏览器返回 WGS-84，先转成高德 GCJ-02，避免系统性偏移
    const converted = await convertGpsToAmap(pos.longitude, pos.latitude)
    renderMap(converted.longitude, converted.latitude)
    await reverseGeocode(converted.longitude, converted.latitude)
  } catch (e) {
    notify((e as Error).message, 'error')
  } finally {
    locating.value = false
  }
}

/** 用户确认后把预览地址写入 user_profile.address */
async function onSaveAddress(): Promise<void> {
  if (!pendingAddress.value) return
  savingAddress.value = true
  try {
    // 高德只能到楼栋/门牌，单元和房号由用户补充后一起保存
    const fullAddress = [pendingAddress.value.trim(), addressExtra.value.trim()].filter(Boolean).join(' ')
    await addAddress({ userId: store.userId, address: fullAddress })
    selectedAddress.value = fullAddress
    pendingAddress.value = ''
    addressExtra.value = ''
    await loadAddresses()
    notify('地址已保存', 'success')
  } finally {
    savingAddress.value = false
  }
}

/**
 * 点击地址项：选中并在地图上定位
 * @param address 地址文本
 */
function selectAddress(address: string): void {
  selectedAddress.value = address
  onSelectAddress()
}

/**
 * 右键地址项：记录目标并打开删除确认
 * @param address 地址文本
 */
function onAddressContextMenu(address: string): void {
  deleteTarget.value = address
  deleteOpen.value = true
}

/** 确认删除地址，成功后刷新列表 */
async function onDeleteAddress(): Promise<void> {
  if (!deleteTarget.value) return
  deleting.value = true
  try {
    await deleteAddress({ userId: store.userId, address: deleteTarget.value })
    if (selectedAddress.value === deleteTarget.value) selectedAddress.value = ''
    if (pendingAddress.value === deleteTarget.value) pendingAddress.value = ''
    notify('地址已删除', 'success')
    await loadAddresses()
    deleteOpen.value = false
    if (selectedAddress.value) onSelectAddress()
  } finally {
    deleting.value = false
    deleteTarget.value = ''
  }
}

/** 选择已有地址后，用高德地理编码定位到地图 */
function onSelectAddress(): void {
  if (!selectedAddress.value || !geocoder.value) return
  geocoder.value.getLocation(selectedAddress.value, (status: string, result: any) => {
    const location = result?.geocodes?.[0]?.location
    if (status === 'complete' && location) {
      renderMap(location.lng, location.lat)
    } else {
      notify('该地址暂时无法在地图上定位', 'error')
    }
  })
}

onMounted(async () => {
  await load()
  await loadAddresses()
  await initMap()
  if (selectedAddress.value) onSelectAddress()
})
</script>

<template>
  <div class="min-h-screen">
    <header class="glass-bar sticky top-0 z-30 border-b border-line/70">
      <div class="mx-auto flex h-16 max-w-5xl items-center justify-between px-6">
        <BrandMark />

        <nav class="flex items-center gap-2">
          <RouterLink to="/shop" class="btn btn-ghost py-2 text-sm">
            <Icon icon="lucide:store" class="size-4" aria-hidden="true" />商城
          </RouterLink>
          <RouterLink v-if="store.isAdmin" to="/admin" class="btn btn-ghost py-2 text-sm">
            <Icon icon="lucide:layout-dashboard" class="size-4" aria-hidden="true" />管理后台
          </RouterLink>
          <button type="button" class="btn btn-ghost py-2 text-sm" @click="onLogout">
            <Icon icon="lucide:log-out" class="size-4" aria-hidden="true" />退出
          </button>
          <ThemeToggle />
        </nav>
      </div>
    </header>

    <main class="mx-auto max-w-5xl px-6 py-10">
      <div v-if="loading" class="flex items-center gap-2 text-ink-soft">
        <Icon icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />加载中…
      </div>

      <div v-else class="grid grid-cols-[280px_1fr] gap-8 max-md:grid-cols-1">
        <!-- 左栏：身份卡 -->
        <aside class="space-y-6">
          <section class="rounded-xl border border-line bg-card p-6">
            <div class="flex flex-col items-center text-center">
              <AvatarRoot class="inline-flex size-24 items-center justify-center overflow-hidden rounded-full border border-line bg-accent-soft">
                <AvatarImage v-if="profile?.avatar" :src="fileUrl(profile.avatar)" alt="头像" class="size-full object-cover" />
                <AvatarFallback class="font-display text-3xl text-accent-strong">{{ initial }}</AvatarFallback>
              </AvatarRoot>
              <h1 class="mt-4 font-display text-xl">{{ store.displayName }}</h1>
              <p class="mt-1 font-mono text-xs text-ink-mute">ID {{ store.userId }}</p>
              <div class="mt-3 flex flex-wrap justify-center gap-1.5">
                <span
                  v-for="r in store.roles"
                  :key="r"
                  class="rounded-full border border-line px-2.5 py-0.5 font-mono text-[11px] text-ink-soft"
                >{{ r }}</span>
              </div>
              <input ref="fileInput" type="file" accept="image/*" class="sr-only" tabindex="-1" @change="onAvatarChange" />
              <button type="button" class="btn btn-ghost mt-5 w-full py-2 text-sm" :disabled="uploading" @click="fileInput?.click()">
                <Icon :icon="uploading ? 'lucide:loader-2' : 'lucide:image-up'" :class="['size-4', uploading && 'animate-spin']" aria-hidden="true" />
                {{ uploading ? '上传中…' : '更换头像' }}
              </button>
            </div>
            <dl class="mt-6 space-y-2 border-t border-line pt-4 text-xs text-ink-mute">
              <div class="flex justify-between gap-2"><dt>创建于</dt><dd class="font-mono">{{ formatTime(profile?.createTime) }}</dd></div>
              <div class="flex justify-between gap-2"><dt>更新于</dt><dd class="font-mono">{{ formatTime(profile?.updateTime) }}</dd></div>
            </dl>
          </section>

          <!-- GitHub 绑定 -->
          <section class="rounded-xl border border-line bg-card p-6">
            <h2 class="flex items-center gap-2 text-sm font-semibold">
              <Icon icon="lucide:github" class="size-4" aria-hidden="true" />GitHub 身份
            </h2>
            <p class="mt-2 text-xs leading-relaxed text-ink-soft">一个账户只能绑定一个 GitHub，一个 GitHub 也只能绑定一个账户。</p>
            <div class="mt-4 flex flex-col gap-2">
              <button type="button" class="btn btn-primary w-full py-2 text-sm" :disabled="ghLoading" @click="onBindGithub">
                <Icon icon="lucide:link" class="size-4" aria-hidden="true" />绑定 GitHub
              </button>
              <AlertDialogRoot>
                <AlertDialogTrigger class="btn btn-danger w-full py-2 text-sm" :disabled="ghLoading">
                  <Icon icon="lucide:unlink" class="size-4" aria-hidden="true" />解除绑定
                </AlertDialogTrigger>
                <AlertDialogPortal>
                  <AlertDialogOverlay class="fixed inset-0 z-50 bg-ink/40" />
                  <AlertDialogContent class="fixed left-1/2 top-1/2 z-50 w-[min(92vw,420px)] -translate-x-1/2 -translate-y-1/2 rounded-xl border border-line bg-card p-6 shadow-xl outline-none">
                    <AlertDialogTitle class="font-display text-lg">解除 GitHub 绑定？</AlertDialogTitle>
                    <AlertDialogDescription class="mt-2 text-sm text-ink-soft">解绑后可以重新绑定其他 GitHub 账户。</AlertDialogDescription>
                    <div class="mt-6 flex items-center justify-end gap-2">
                      <AlertDialogCancel class="btn btn-ghost py-2 text-sm">取消</AlertDialogCancel>
                      <AlertDialogAction class="btn btn-danger py-2 text-sm" @click="onUnbindGithub">确认解绑</AlertDialogAction>
                    </div>
                  </AlertDialogContent>
                </AlertDialogPortal>
              </AlertDialogRoot>
            </div>
          </section>
        </aside>

        <!-- 右栏：资料编辑 + 收货地址 -->
        <div class="space-y-6">
        <section class="rounded-xl border border-line bg-card p-8 max-md:p-5">
          <h2 class="font-display text-2xl">个人资料</h2>
          <p class="mt-1 text-sm text-ink-soft">留空的字段不会被修改。</p>
          <form class="mt-8 grid grid-cols-2 gap-x-6 gap-y-5 max-md:grid-cols-1" novalidate @submit.prevent="onSave">
            <div class="space-y-1.5">
              <Label for="p-nick" class="text-sm font-medium">昵称</Label>
              <input id="p-nick" v-model="form.nickName" class="field" maxlength="255" />
              <p v-if="errors.nickName" class="text-xs text-danger">{{ errors.nickName }}</p>
            </div>
            <div class="space-y-1.5">
              <Label for="p-phone" class="text-sm font-medium">电话</Label>
              <input id="p-phone" v-model="form.phone" class="field" inputmode="tel" autocomplete="tel" maxlength="255" />
              <p v-if="errors.phone" class="text-xs text-danger">{{ errors.phone }}</p>
            </div>
            <div class="col-span-2 space-y-1.5 max-md:col-span-1">
              <Label for="p-email" class="text-sm font-medium">邮箱</Label>
              <input id="p-email" v-model="form.email" type="email" class="field" autocomplete="email" maxlength="255" />
              <p v-if="errors.email" class="text-xs text-danger">{{ errors.email }}</p>
            </div>
            <div class="col-span-2 space-y-1.5 max-md:col-span-1">
              <Label for="p-bio" class="text-sm font-medium">简介</Label>
              <textarea id="p-bio" v-model="form.bio" rows="4" class="field resize-y" maxlength="255"></textarea>
              <p class="flex justify-between text-xs text-ink-mute">
                <span class="text-danger">{{ errors.bio }}</span><span class="font-mono">{{ form.bio.length }}/255</span>
              </p>
            </div>
            <div class="col-span-2 flex items-center justify-end gap-2 border-t border-line pt-5 max-md:col-span-1">
              <button type="button" class="btn btn-ghost" :disabled="saving" @click="fillForm">重置</button>
              <button type="submit" class="btn btn-primary" :disabled="saving">
                <Icon v-if="saving" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />保存
              </button>
            </div>
          </form>
        </section>

        <!-- 收货地址 -->
        <section class="rounded-xl border border-line bg-card p-8 max-md:p-5">
          <h2 class="flex items-center gap-2 font-display text-2xl">
            <Icon icon="lucide:map-pin" class="size-5" aria-hidden="true" />收货地址
          </h2>
          <p class="mt-1 text-sm text-ink-soft">选择已保存的地址会在地图上定位；也可以获取当前位置，确认后保存。</p>

          <div class="mt-6 space-y-4">
            <div class="space-y-1.5">
              <Label class="text-sm font-medium">我的地址</Label>
              <p class="text-xs text-ink-mute">点击选择并在地图定位，右键可删除。</p>
              <ul class="mt-2 space-y-2">
                <li v-for="a in addresses" :key="a">
                  <button
                    type="button"
                    class="w-full break-all rounded-lg border px-3 py-2 text-left text-sm transition-colors"
                    :class="selectedAddress === a ? 'border-accent bg-accent-soft/50' : 'border-line bg-card hover:bg-accent-soft/30'"
                    @click="selectAddress(a)"
                    @contextmenu.prevent="onAddressContextMenu(a)"
                  >
                    {{ a }}
                  </button>
                </li>
                <li v-if="!addresses.length" class="rounded-lg border border-dashed border-line px-3 py-4 text-center text-xs text-ink-mute">
                  还没有保存地址，先用“获取当前位置”添加一条
                </li>
              </ul>
            </div>

            <div v-if="pendingAddress" class="rounded-lg border border-line bg-accent-soft/40 p-4">
              <p class="text-xs text-ink-mute">待保存地址</p>
              <p class="mt-1 text-sm leading-6">{{ pendingAddress }}</p>
              <input
                v-model="addressExtra"
                type="text"
                class="mt-2 w-full rounded-lg border border-line bg-paper px-3 py-2 text-sm outline-none focus:border-accent"
                placeholder="补充单元/房号，如 3 单元 502"
              />
              <div class="mt-3 flex justify-end">
                <button type="button" class="btn btn-primary py-2 text-sm" :disabled="savingAddress" @click="onSaveAddress">
                  <Icon v-if="savingAddress" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />
                  保存到我的地址
                </button>
              </div>
            </div>

            <div class="flex flex-wrap items-center gap-3">
              <button type="button" class="btn btn-ghost py-2 text-sm" :disabled="locating" @click="onLocate">
                <Icon
                  :icon="locating ? 'lucide:loader-2' : 'lucide:locate-fixed'"
                  :class="['size-4', locating && 'animate-spin']"
                  aria-hidden="true"
                />
                {{ locating ? '定位中…' : '获取当前位置' }}
              </button>
              <span v-if="locationAccuracy > 0" class="text-xs text-ink-mute">
                定位精度约 ±{{ locationAccuracy }} 米<template v-if="locationAccuracy > 30">，可拖动地图标记微调</template>
              </span>
            </div>

            <div>
              <div ref="mapEl" class="h-[320px] w-full overflow-hidden rounded-xl border border-line bg-accent-soft/30"></div>
              <p v-if="mapError" class="mt-2 text-xs text-danger">{{ mapError }}</p>
            </div>
          </div>

          <AlertDialogRoot :open="deleteOpen" @update:open="deleteOpen = $event">
            <AlertDialogPortal>
              <AlertDialogOverlay class="fixed inset-0 z-50 bg-ink/40" />
              <AlertDialogContent class="fixed left-1/2 top-1/2 z-50 w-[min(92vw,420px)] -translate-x-1/2 -translate-y-1/2 rounded-xl border border-line bg-card p-6 shadow-xl outline-none">
                <AlertDialogTitle class="font-display text-lg">删除这条地址？</AlertDialogTitle>
                <AlertDialogDescription class="mt-2 break-all text-sm text-ink-soft">{{ deleteTarget }}</AlertDialogDescription>
                <div class="mt-6 flex items-center justify-end gap-2">
                  <AlertDialogCancel class="btn btn-ghost py-2 text-sm">取消</AlertDialogCancel>
                  <button type="button" class="btn btn-danger py-2 text-sm" :disabled="deleting" @click="onDeleteAddress">
                    <Icon v-if="deleting" icon="lucide:loader-2" class="size-4 animate-spin" aria-hidden="true" />
                    确认删除
                  </button>
                </div>
              </AlertDialogContent>
            </AlertDialogPortal>
          </AlertDialogRoot>
        </section>
        </div>
      </div>
    </main>
  </div>
</template>
