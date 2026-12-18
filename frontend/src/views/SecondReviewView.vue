<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSecondQueue, secondReview, batchSecondReview, getReviewHistory } from '../api/review'
import { getApplication, downloadAttachment } from '../api/application'
import StatusTag from '../components/StatusTag.vue'
import ReviewTimeline from '../components/ReviewTimeline.vue'

const queue = ref([])
const loading = ref(false)
const selection = ref([])

const dialogVisible = ref(false)
const current = ref(null)
const history = ref([])
const comment = ref('')
const approvedPoints = ref(0)
const actionLoading = ref(false)

async function load() {
  loading.value = true
  try {
    queue.value = (await getSecondQueue()).data
    selection.value = []
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

async function openReview(row) {
  try {
    current.value = (await getApplication(row.id)).data
    history.value = (await getReviewHistory(row.id)).data
    comment.value = ''
    approvedPoints.value = Number(row.pointsRequested)
    dialogVisible.value = true
  } catch {
    // the axios interceptor already showed the error
  }
}

async function act(action) {
  if ((action === 'REJECT' || action === 'RETURN') && !comment.value.trim()) {
    ElMessage.warning('Please write a comment explaining the rejection / return')
    return
  }
  actionLoading.value = true
  try {
    const payload = {
      action,
      comment: comment.value.trim() || null,
      pointsApproved: action === 'APPROVE' ? approvedPoints.value : null,
    }
    await secondReview(current.value.id, payload)
    ElMessage.success(action === 'APPROVE' ? 'Approved' : 'Review saved')
    dialogVisible.value = false
    load()
  } catch {
    // the axios interceptor already showed the error
  } finally {
    actionLoading.value = false
  }
}

async function batchApprove() {
  try {
    await ElMessageBox.confirm(
      `Approve ${selection.value.length} application(s) with their requested points?`,
      'Batch approve',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    const res = await batchSecondReview({ ids: selection.value.map((r) => r.id), comment: null })
    ElMessage.success(`Approved ${res.data} application(s)`)
    load()
  } catch {
    // the axios interceptor already showed the error
  }
}

function formatSize(bytes) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <h2>Second Review — my classes</h2>
      <div class="actions">
        <el-button :disabled="selection.length === 0" type="primary" @click="batchApprove">
          <el-icon><Select /></el-icon>&nbsp;Batch approve ({{ selection.length }})
        </el-button>
        <el-button @click="load">
          <el-icon><Refresh /></el-icon>&nbsp;Refresh
        </el-button>
      </div>
    </div>
    <el-table :data="queue" v-loading="loading" border stripe empty-text="Nothing waiting — queue is clear 🎉" @selection-change="(rows) => (selection = rows)">
      <el-table-column type="selection" width="45" />
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column label="Student" width="160">
        <template #default="{ row }">{{ row.studentName }} ({{ row.studentNo }})</template>
      </el-table-column>
      <el-table-column prop="title" label="Title" />
      <el-table-column prop="categoryName" label="Category" width="190" />
      <el-table-column prop="pointsRequested" label="Points" width="90" />
      <el-table-column label="Actions" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="openReview(row)">Review</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="Second review (final)" width="620px">
      <template v-if="current">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="Student">
            {{ current.studentName }} ({{ current.studentNo }}, {{ current.className }})
          </el-descriptions-item>
          <el-descriptions-item label="Category">{{ current.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="Title" :span="2">{{ current.title }}</el-descriptions-item>
          <el-descriptions-item label="Points requested">{{ current.pointsRequested }}</el-descriptions-item>
          <el-descriptions-item label="Status">
            <StatusTag :status="current.status" />
          </el-descriptions-item>
          <el-descriptions-item label="Description" :span="2">{{ current.description || '—' }}</el-descriptions-item>
        </el-descriptions>

        <h4 class="section">Attachments</h4>
        <el-table v-if="current.attachments.length" :data="current.attachments" size="small" border>
          <el-table-column prop="originalName" label="File" />
          <el-table-column label="Size" width="100">
            <template #default="{ row }">{{ formatSize(row.size) }}</template>
          </el-table-column>
          <el-table-column label="" width="110">
            <template #default="{ row }">
              <el-button link type="primary" @click="downloadAttachment(row)">Download</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-text v-else type="info">No attachments</el-text>

        <h4 class="section">History</h4>
        <ReviewTimeline :records="history" />

        <h4 class="section">Your decision</h4>
        <el-form label-width="160px">
          <el-form-item label="Approved points">
            <el-input-number v-model="approvedPoints" :min="0.01" :precision="2" :step="1" style="width: 180px" />
          </el-form-item>
          <el-form-item label="Comment">
            <el-input v-model="comment" type="textarea" :rows="2" placeholder="Comment (required for return / reject)" />
          </el-form-item>
        </el-form>
        <div class="actions">
          <el-button type="primary" :loading="actionLoading" @click="act('APPROVE')">Approve (final)</el-button>
          <el-button type="warning" :loading="actionLoading" @click="act('RETURN')">Return for changes</el-button>
          <el-button type="danger" :loading="actionLoading" @click="act('REJECT')">Reject</el-button>
        </div>
      </template>
    </el-dialog>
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

.section {
  margin: 16px 0 8px;
}
</style>
