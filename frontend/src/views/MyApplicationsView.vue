<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getMyApplications, getApplication, createApplication, updateApplication,
  uploadAttachment, deleteAttachment, downloadAttachment,
} from '../api/application'
import { getTerms, getCategories } from '../api/category'

const applications = ref([])
const loading = ref(false)

const categories = ref([])

const STATUS_META = {
  PENDING_FIRST: { label: 'Pending first review', type: 'warning' },
  PENDING_SECOND: { label: 'Pending second review', type: 'warning' },
  APPROVED: { label: 'Approved', type: 'success' },
  REJECTED: { label: 'Rejected', type: 'danger' },
  RETURNED: { label: 'Returned', type: 'info' },
}
const statusMeta = (s) => STATUS_META[s] || { label: s, type: '' }

// ---- create / edit dialog ----
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ categoryId: null, title: '', description: '', pointsRequested: 0 })
const saving = ref(false)
const isEdit = ref(false)

const rules = {
  categoryId: [{ required: true, message: 'Category is required', trigger: 'change' }],
  title: [{ required: true, message: 'Title is required', trigger: 'blur' }],
  pointsRequested: [{ required: true, message: 'Points are required', trigger: 'blur' }],
}

// ---- details dialog (with attachments) ----
const detailsVisible = ref(false)
const details = ref(null)
const uploading = ref(false)

async function load() {
  loading.value = true
  try {
    applications.value = (await getMyApplications()).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    if (categories.value.length === 0) {
      const terms = (await getTerms()).data
      const active = terms.find((t) => t.isActive) || terms[0]
      if (active) {
        categories.value = (await getCategories({ termId: active.id })).data
      }
    }
  } catch {
    // the axios interceptor already showed the error
  }
}

async function openCreate() {
  isEdit.value = false
  editingId.value = null
  form.categoryId = null
  form.title = ''
  form.description = ''
  form.pointsRequested = 0
  await loadCategories()
  dialogVisible.value = true
}

async function openEdit(row) {
  isEdit.value = true
  editingId.value = row.id
  form.categoryId = row.categoryId
  form.title = row.title
  form.description = row.description || ''
  form.pointsRequested = Number(row.pointsRequested)
  await loadCategories()
  dialogVisible.value = true
}

async function save() {
  let valid = true
  try {
    await formRef.value.validate()
  } catch {
    valid = false
  }
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      categoryId: form.categoryId,
      title: form.title,
      description: form.description,
      pointsRequested: form.pointsRequested,
    }
    if (isEdit.value) {
      await updateApplication(editingId.value, payload)
    } else {
      await createApplication(payload)
    }
    ElMessage.success(isEdit.value ? 'Resubmitted' : 'Submitted')
    dialogVisible.value = false
    load()
  } catch {
    // the axios interceptor already showed the error
  } finally {
    saving.value = false
  }
}

async function openDetails(row) {
  try {
    details.value = (await getApplication(row.id)).data
    detailsVisible.value = true
  } catch {
    // the axios interceptor already showed the error
  }
}

async function handleUpload(options) {
  uploading.value = true
  try {
    await uploadAttachment(details.value.id, options.file)
    ElMessage.success('Attachment uploaded')
    details.value = (await getApplication(details.value.id)).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    uploading.value = false
  }
}

async function removeAttachment(attachment) {
  try {
    await ElMessageBox.confirm(`Delete "${attachment.originalName}"?`, 'Confirm', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteAttachment(attachment.id)
    ElMessage.success('Deleted')
    details.value = (await getApplication(details.value.id)).data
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
      <h2>My Applications</h2>
      <el-button type="primary" @click="openCreate">New application</el-button>
    </div>
    <el-table :data="applications" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="title" label="Title" />
      <el-table-column prop="categoryName" label="Category" />
      <el-table-column prop="pointsRequested" label="Points" width="90" />
      <el-table-column label="Status" width="190">
        <template #default="{ row }">
          <el-tag :type="statusMeta(row.status).type">{{ statusMeta(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="Updated" width="170">
        <template #default="{ row }">{{ row.updatedAt?.replace('T', ' ') }}</template>
      </el-table-column>
      <el-table-column label="Actions" width="200">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetails(row)">Details</el-button>
          <el-button v-if="row.status === 'RETURNED'" link type="warning" @click="openEdit(row)">
            Edit &amp; resubmit
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- create / edit dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? 'Edit & resubmit' : 'New application'"
      width="500px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="Category" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="Choose a category" style="width: 100%">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Title" prop="title">
          <el-input v-model="form.title" placeholder="e.g. Blood donation service" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="optional" />
        </el-form-item>
        <el-form-item label="Points" prop="pointsRequested">
          <el-input-number v-model="form.pointsRequested" :min="0.01" :precision="2" :step="1" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">
          {{ isEdit ? 'Resubmit' : 'Submit' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- details dialog with attachments -->
    <el-dialog v-model="detailsVisible" title="Application details" width="560px">
      <template v-if="details">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="Title">{{ details.title }}</el-descriptions-item>
          <el-descriptions-item label="Category">{{ details.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="Points requested">{{ details.pointsRequested }}</el-descriptions-item>
          <el-descriptions-item label="Status">
            <el-tag :type="statusMeta(details.status).type">{{ statusMeta(details.status).label }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="Description">{{ details.description || '—' }}</el-descriptions-item>
        </el-descriptions>

        <h4 class="attachments-title">Attachments ({{ details.attachments.length }}/5)</h4>
        <el-table :data="details.attachments" size="small" border>
          <el-table-column prop="originalName" label="File" />
          <el-table-column label="Size" width="100">
            <template #default="{ row }">{{ formatSize(row.size) }}</template>
          </el-table-column>
          <el-table-column label="Actions" width="170">
            <template #default="{ row }">
              <el-button link type="primary" @click="downloadAttachment(row)">Download</el-button>
              <el-button link type="danger" @click="removeAttachment(row)">Delete</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-upload
          class="upload"
          :show-file-list="false"
          :http-request="handleUpload"
          accept=".pdf,.jpg,.jpeg,.png"
          :disabled="uploading"
        >
          <el-button :loading="uploading" type="primary" plain>Upload attachment</el-button>
          <template #tip>
            <div class="el-upload__tip">PDF, JPG or PNG, max 5 MB each, at most 5 files</div>
          </template>
        </el-upload>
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

.attachments-title {
  margin: 16px 0 8px;
}

.upload {
  margin-top: 12px;
}
</style>
