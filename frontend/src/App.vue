<script setup>
import { watchEffect } from 'vue'
import { useUiStore } from './stores/ui'

// One place that owns the html.dark class - Element Plus dark vars and our
// own overrides in main.css both key off it.
const ui = useUiStore()

watchEffect(() => {
  document.documentElement.classList.toggle('dark', ui.theme === 'dark')
})
</script>

<template>
  <!-- Login page and main layout render inside this single router-view. -->
  <router-view v-slot="{ Component }">
    <transition name="fade" mode="out-in">
      <component :is="Component" />
    </transition>
  </router-view>
</template>
