<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

// Tiny ECharts wrapper: one component, one chart, one option prop.
const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '320px' },
})

const el = ref(null)
let chart = null

function render() {
  if (!chart && el.value) {
    chart = echarts.init(el.value)
  }
  if (chart) {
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
</script>

<template>
  <div ref="el" :style="{ height, width: '100%' }" />
</template>
