<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { useUiStore } from '../stores/ui'

// Tiny ECharts wrapper: one component, one chart, one option prop.
// Re-initialized on theme change so the chart matches dark/light mode.
const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '320px' },
})

const ui = useUiStore()
const el = ref(null)
let chart = null

function render() {
  if (chart) {
    chart.dispose()
    chart = null
  }
  if (el.value) {
    chart = echarts.init(el.value, ui.theme === 'dark' ? 'dark' : undefined)
    chart.setOption(props.option)
  }
}

function resize() {
  if (chart) chart.resize()
}

onMounted(() => {
  render()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  if (chart) {
    chart.dispose()
    chart = null
  }
})

watch(() => props.option, render, { deep: true })
watch(() => ui.theme, render)
</script>

<template>
  <div ref="el" :style="{ height, width: '100%' }" />
</template>
