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

      <el-table :data="score.contributions" border>
        <el-table-column prop="categoryName" label="Category" />
        <el-table-column prop="approvedPoints" label="Approved points" width="140" />
        <el-table-column prop="cap" label="Cap" width="100" />
        <el-table-column prop="weight" label="Weight" width="100" />
        <el-table-column label="Contribution" width="140">
          <template #default="{ row }">
            <b>{{ row.contribution }}</b>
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
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
  margin-bottom: 16px;
}

.total-label {
  color: #909399;
  font-size: 14px;
}

.total-value {
  font-size: 40px;
  font-weight: 700;
  color: #409eff;
  margin: 4px 0;
}

.total-formula {
  color: #909399;
  font-size: 12px;
}

.hint {
  margin-top: 16px;
}
</style>
