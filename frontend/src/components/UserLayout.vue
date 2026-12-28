<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Icon } from '@iconify/vue'
import logo from '@/assets/logo.png'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { useUserStore } from '@/stores/user'
import { fileUrl } from '@/utils/request'

/**
 * 用户端公共布局：毛玻璃吸顶导航 + 内容插槽 + 页脚。
 * 导航项按登录态与角色动态显示，退出后回到登录页。
 */
const store = useUserStore()
const route = useRoute()
const router = useRouter()

/** 导航项：管理后台仅 ADMIN 可见 */
const navItems = computed(() => {
  const items = [
    { to: '/shop', label: '商城', icon: 'lucide:store' },
    { to: '/orders', label: '我的订单', icon: 'lucide:receipt-text' },
    { to: '/me', label: '个人中心', icon: 'lucide:user-round' },
  ]
  if (store.isAdmin) items.push({ to: '/admin', label: '管理后台', icon: 'lucide:shield-check' })
  return items
})

/** 头像地址；无头像时用昵称首字生成文字头像 */
const avatar = computed(() => fileUrl(store.profile?.avatar))
const initial = computed(() => store.displayName.slice(0, 1).toUpperCase())

/**
 * 判断导航项是否处于激活态。
 * @param to 目标路径
 * @returns 是否激活
 */
function isActive(to: string): boolean {
  return route.path === to || route.path.startsWith(`${to}/`)
}

/** 退出登录并回登录页 */
function onLogout(): void {
  store.logout()
  router.replace('/login')
}

onMounted(() => {
  // 头部需要昵称与头像，未加载过资料时补一次；失败不打断页面
  if (store.isLogin && !store.profile) store.fetchProfile().catch(() => {})
})
</script>

<template>
  <div class="flex min-h-screen flex-col bg-paper">
    <header class="glass-bar sticky top-0 z-40 border-b border-line/70">
      <div class="mx-auto flex h-16 w-full max-w-7xl items-center gap-4 px-4 sm:px-6 lg:px-8">
        <RouterLink to="/shop" class="group flex shrink-0 items-center gap-2.5 outline-none">
          <img
            :src="logo"
            alt="大众商城"
            width="34"
            height="34"
            class="size-9 rounded-full bg-card shadow-soft transition-transform duration-300 group-hover:scale-105"
          />
          <span class="font-display text-[19px] font-semibold tracking-tight text-ink">大众商城</span>
        </RouterLink>

        <nav class="ml-2 hidden items-center gap-1 md:flex">
          <RouterLink
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            class="relative flex items-center gap-1.5 rounded-pill px-3.5 py-2 text-sm font-medium transition-colors"
            :class="isActive(item.to) ? 'bg-accent-soft text-accent-strong' : 'text-ink-soft hover:bg-ink/5 hover:text-ink'"
          >
            <Icon :icon="item.icon" class="size-4" aria-hidden="true" />
            {{ item.label }}
          </RouterLink>
        </nav>

        <div class="ml-auto flex items-center gap-2">
          <RouterLink
            v-if="store.isLogin"
            to="/me"
            class="flex items-center gap-2 rounded-pill border border-line bg-card py-1 pl-1 pr-3 transition-all hover:-translate-y-0.5 hover:shadow-soft"
          >
            <img v-if="avatar" :src="avatar" alt="" class="size-7 rounded-full object-cover" />
            <span
              v-else
              class="grid size-7 place-items-center rounded-full bg-accent/10 text-xs font-semibold text-accent"
            >{{ initial }}</span>
            <span class="hidden max-w-28 truncate text-sm text-ink sm:block">{{ store.displayName }}</span>
          </RouterLink>
          <button
            v-if="store.isLogin"
            type="button"
            class="grid size-9 place-items-center rounded-full text-ink-mute transition-colors hover:bg-danger/5 hover:text-danger"
            aria-label="退出登录"
            @click="onLogout"
          >
            <Icon icon="lucide:log-out" class="size-4" aria-hidden="true" />
          </button>
          <ThemeToggle />
          <RouterLink v-if="!store.isLogin" to="/login" class="btn btn-primary !px-4 !py-2 text-sm">登录</RouterLink>
        </div>
      </div>

      <!-- 移动端二级导航 -->
      <nav class="flex gap-1 overflow-x-auto border-t border-line/60 px-4 py-2 md:hidden">
        <RouterLink
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="flex shrink-0 items-center gap-1.5 rounded-pill px-3 py-1.5 text-sm transition-colors"
          :class="isActive(item.to) ? 'bg-accent-soft text-accent-strong' : 'text-ink-soft'"
        >
          <Icon :icon="item.icon" class="size-4" aria-hidden="true" />
          {{ item.label }}
        </RouterLink>
      </nav>
    </header>

    <main class="flex-1">
      <slot />
    </main>

    <footer class="mt-16 border-t border-line/70 bg-card/60">
      <div class="mx-auto flex w-full max-w-7xl flex-col gap-2 px-4 py-8 text-sm text-ink-mute sm:flex-row sm:items-center sm:justify-between sm:px-6 lg:px-8">
        <p class="font-display text-ink-soft">大众商城 · 好物不贵，人人都能逛</p>
        <p class="font-mono text-xs tracking-[0.18em]">DAZHONG MALL</p>
      </div>
    </footer>
  </div>
</template>
