<script setup lang="ts">
import { Icon } from '@iconify/vue'
import logo from '@/assets/logo.png'
import BrandMark from '@/components/BrandMark.vue'

/**
 * 登录 / 注册共用的双栏外壳：左侧品牌区（移动端隐藏），右侧表单插槽。
 * @prop title 表单标题
 * @prop subtitle 表单副标题
 */
defineProps<{ title: string; subtitle: string }>()
</script>

<template>
  <main class="grid min-h-screen grid-cols-[1.05fr_1fr] max-md:grid-cols-1">
    <!-- 品牌区：渐变光斑 + 漂浮动画，替代原来的纯色块 -->
    <section class="relative flex flex-col justify-between overflow-hidden border-r border-line/60 bg-accent-soft px-14 py-12 max-md:hidden">
      <div class="pointer-events-none absolute inset-0" aria-hidden="true">
        <div class="float-slow absolute -left-20 top-10 size-72 rounded-full bg-accent/25 blur-3xl"></div>
        <div class="float-slow absolute bottom-0 right-[-4rem] size-96 rounded-full bg-heart/10 blur-3xl [animation-delay:-4s]"></div>
        <div class="absolute inset-0 bg-[radial-gradient(circle_at_20%_15%,rgba(255,255,255,0.65),transparent_55%)]"></div>
      </div>

      <div class="relative">
        <BrandMark :size="40" with-en />
      </div>

      <div class="relative max-w-md">
        <img
          :src="logo"
          alt=""
          aria-hidden="true"
          width="168"
          height="168"
          class="float-slow rounded-full bg-card shadow-glow"
        />
        <p class="reveal mt-10 font-display text-[38px] font-semibold leading-[1.28] tracking-tight text-ink">
          好物不贵，<br />人人都能逛。
        </p>
        <p class="reveal mt-5 flex items-center gap-2 text-[15px] text-ink-soft" style="--i: 1">
          <Icon icon="lucide:heart" class="size-4 shrink-0 text-heart" aria-hidden="true" />
          欢迎来到大众商城
        </p>
      </div>

      <p class="relative text-xs tracking-[0.22em] text-ink-mute">DAZHONG MALL</p>
    </section>

    <section class="flex items-center justify-center px-6 py-12">
      <div class="reveal-fast w-full max-w-sm">
        <BrandMark class="mb-8 md:hidden" />
        <h1 class="font-display text-[30px] font-semibold tracking-tight text-ink">{{ title }}</h1>
        <p class="mt-2 text-sm text-ink-soft">{{ subtitle }}</p>
        <div class="mt-8">
          <slot />
        </div>
      </div>
    </section>
  </main>
</template>
