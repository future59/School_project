<script setup>
import { onMounted, ref } from 'vue'
import { getMyScore, exportStudentReport } from '../api/score'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const score = ref(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    score.value = (await getMyScore()).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

// How much of the category's possible contribution is reached
// (possible = cap × weight, when the cap is fully used).
function sharePercent(row) {
  const possible = Number(row.cap) * Number(row.weight)
  if (!possible) return 0
  return Math.round((Number(row.contribution) / possible) * 100)
}

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <div class="toolbar">
      <h2>My Scores</h2>
      <div class="actions">
        <el-button type="primary" plain @click="exportStudentReport(auth.user?.id)">
          Export my report
        </el-button>
        <el-button @click="load">Refresh</el-button>
      </div>
    </div>

    <template v-if="score">
      <div class="total-card">
        <div class="total-label">Total score</div>
        <div class="total-value">{{ score.total }}</div>
        <div class="total-formula">
          = base score ({{ score.baseScore }}) + category contributions − deductions ({{ score.deductions }})
        </div>
      </div>

      <el-table :data="score.contributions" border stripe>
        <el-table-column prop="categoryName" label="Category" />
        <el-table-column prop="approvedPoints" label="Approved points" width="130" />
        <el-table-column prop="cap" label="Cap" width="90" />
        <el-table-column prop="weight" label="Weight" width="90" />
        <el-table-column label="Contribution" width="110">
          <template #default="{ row }">
            <b>{{ row.contribution }}</b>
          </template>
        </el-table-column>
        <el-table-column label="Share of possible" min-width="180">
          <template #default="{ row }">
            <el-progress
              :percentage="sharePercent(row)"
              :stroke-width="10"
              :show-text="false"
              :color="sharePercent(row) >= 100 ? '#67c23a' : '#409eff'"
            />
            <span class="share-text">{{ sharePercent(row) }}%</span>
          </template>
        </el-table-column>
      </el-table>

      <el-alert
        class="hint"
        type="info"
        :closable="false"
        title="Total = base score + category contributions − deductions. Only approved applications count; caps and weights come from the database."
      />
    </template>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.actions {
  display: flex;
  gap: 8px;
}

.total-card {
  background: linear-gradient(135deg, #1f2d3d 0%, #2d4a6b 100%);
  border-radius: 12px;
  padding: 24px;
  text-align: center;
  margin-bottom: 16px;
}

.total-label {
  color: #cfd8e3;
  font-size: 14px;
}

.total-value {
  font-size: 44px;
  font-weight: 700;
  color: #ffffff;
  margin: 4px 0;
}

.total-formula {
  color: #a8b6c8;
  font-size: 12px;
}

.share-text {
  font-size: 12px;
  color: #909399;
  margin-left: 6px;
}

.hint {
  margin-top: 16px;
}
</style>
