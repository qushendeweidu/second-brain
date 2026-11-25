<script setup lang="ts">
import NoticeHost from '@/components/NoticeHost.vue'
</script>

<template>
  <RouterView v-slot="{ Component, route }">
    <Transition name="page" mode="out-in">
      <component :is="Component" :key="route.path" />
    </Transition>
  </RouterView>
  <NoticeHost />
</template>
