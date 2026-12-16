<script setup>
defineProps({
  records: { type: Array, default: () => [] },
})

const actionType = (action) =>
  ({ APPROVE: 'success', REJECT: 'danger', RETURN: 'warning' })[action] || 'info'
</script>

<template>
  <el-timeline v-if="records.length">
    <el-timeline-item
      v-for="r in records"
      :key="r.id"
      :timestamp="r.createdAt?.replace('T', ' ')"
      :type="actionType(r.action)"
    >
      <b>{{ r.reviewerName }}</b> — {{ r.action }} ({{ r.fromStatus }} → {{ r.toStatus }})
      <div v-if="r.comment" class="comment">“{{ r.comment }}”</div>
    </el-timeline-item>
  </el-timeline>
  <el-empty v-else description="No review history yet" :image-size="60" />
</template>

<style scoped>
.comment {
  color: #909399;
  margin-top: 4px;
}
</style>
