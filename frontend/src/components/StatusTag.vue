<script setup>
import { computed } from 'vue'
import { statusMeta } from '../utils/status'

// One status tag everywhere: colored dot + label, consistent across views.
const props = defineProps({
  status: { type: String, required: true },
})

const meta = computed(() => statusMeta(props.status))

const dotColor = computed(() => {
  switch (meta.value.type) {
    case 'success': return '#67c23a'
    case 'danger': return '#f56c6c'
    case 'warning': return '#e6a23c'
    default: return '#909399'
  }
})
</script>

<template>
  <span class="status-tag">
    <span class="dot" :style="{ background: dotColor }" />
    <el-tag :type="meta.type" size="small" effect="light">{{ meta.label }}</el-tag>
  </span>
</template>

<style scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}
</style>
