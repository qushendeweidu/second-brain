<script setup lang="ts">
import { Icon } from '@iconify/vue'
import { useTheme } from '@/utils/theme'

const { theme, toggleTheme } = useTheme()
</script>

<template>
  <button
    type="button"
    class="grid size-9 place-items-center rounded-full text-ink-mute transition-colors hover:bg-accent-soft hover:text-accent"
    :aria-label="theme === 'dark' ? '切换到浅色模式' : '切换到深色模式'"
    :title="theme === 'dark' ? '切换到浅色模式' : '切换到深色模式'"
    @click="toggleTheme"
  >
    <Icon :icon="theme === 'dark' ? 'lucide:moon' : 'lucide:sun'" class="size-4" aria-hidden="true" />
  </button>
</template>
