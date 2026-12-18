<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getFirstQueue, firstReview, getReviewHistory } from '../api/review'
import { getApplication, downloadAttachment } from '../api/application'
import StatusTag from '../components/StatusTag.vue'
import ReviewTimeline from '../components/ReviewTimeline.vue'

const queue = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const current = ref(null)
const history = ref([])
const comment = ref('')
const actionLoading = ref(false)

async function load() {
  loading.value = true
  try {
    queue.value = (await getFirstQueue()).data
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
    await firstReview(current.value.id, { action, comment: comment.value.trim() || null })
    ElMessage.success('Review saved')
    dialogVisible.value = false
    load()
  } catch {
    // the axios interceptor already showed the error
  } finally {
    actionLoading.value = false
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
      <h2>First Review — my class</h2>
      <el-button @click="load">
        <el-icon><Refresh /></el-icon>&nbsp;Refresh
      </el-button>
    </div>
    <el-table :data="queue" v-loading="loading" border stripe empty-text="Nothing waiting — queue is clear 🎉">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column label="Student" width="160">
        <template #default="{ row }">{{ row.studentName }} ({{ row.studentNo }})</template>
      </el-table-column>
      <el-table-column prop="title" label="Title" />
      <el-table-column prop="categoryName" label="Category" width="190" />
      <el-table-column prop="pointsRequested" label="Points" width="90" />
      <el-table-column prop="createdAt" label="Submitted" width="170">
        <template #default="{ row }">{{ row.createdAt?.replace('T', ' ') }}</template>
      </el-table-column>
      <el-table-column label="Actions" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="openReview(row)">Review</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="First review" width="620px">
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
        <el-input v-model="comment" type="textarea" :rows="2" placeholder="Comment (required for return / reject)" />
        <div class="actions">
          <el-button type="primary" :loading="actionLoading" @click="act('APPROVE')">
            Approve → second review
          </el-button>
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

.section {
  margin: 16px 0 8px;
}

.actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}
</style>
