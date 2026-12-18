<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getTerms, getCategories, createCategory, updateCategory, deleteCategory,
} from '../api/category'

const terms = ref([])
const selectedTermId = ref(null)
const categories = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ name: '', description: '', pointsCap: 0, weight: 0, sortOrder: 0 })
const saving = ref(false)

const rules = {
  name: [{ required: true, message: 'Name is required', trigger: 'blur' }],
  pointsCap: [{ required: true, message: 'Points cap is required', trigger: 'blur' }],
  weight: [{ required: true, message: 'Weight is required', trigger: 'blur' }],
}

const termLabel = (t) =>
  `${t.academicYear} · semester ${t.semester}${t.isActive ? ' (active)' : ''}`

const selectedTermLabel = () => {
  const t = terms.value.find((x) => x.id === selectedTermId.value)
  return t ? termLabel(t) : ''
}

async function load() {
  loading.value = true
  try {
    categories.value = (await getCategories({ termId: selectedTermId.value })).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

async function loadTerms() {
  try {
    terms.value = (await getTerms()).data
    if (selectedTermId.value === null) {
      const active = terms.value.find((t) => t.isActive)
      selectedTermId.value = active ? active.id : terms.value[0]?.id ?? null
    }
  } catch {
    // the axios interceptor already showed the error
  }
}

function onTermChange() {
  load()
}

async function openCreate() {
  editingId.value = null
  form.name = ''
  form.description = ''
  form.pointsCap = 0
  form.weight = 0
  form.sortOrder = 0
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.name = row.name
  form.description = row.description || ''
  form.pointsCap = Number(row.pointsCap)
  form.weight = Number(row.weight)
  form.sortOrder = row.sortOrder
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
      termId: selectedTermId.value,
      name: form.name,
      description: form.description,
      pointsCap: form.pointsCap,
      weight: form.weight,
      sortOrder: form.sortOrder,
    }
    if (editingId.value === null) {
      await createCategory(payload)
    } else {
      await updateCategory(editingId.value, payload)
    }
    ElMessage.success('Saved')
    dialogVisible.value = false
    load()
  } catch {
    // the axios interceptor already showed the error
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete category "${row.name}"?`, 'Confirm', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteCategory(row.id)
    ElMessage.success('Deleted')
    load()
  } catch {
    // the axios interceptor already showed the error
  }
}

onMounted(async () => {
  await loadTerms()
  await load()
})
</script>

<template>
  <div>
    <div class="toolbar">
      <h2>Categories &amp; Rules</h2>
      <div class="actions">
        <el-select v-model="selectedTermId" style="width: 280px" @change="onTermChange">
          <el-option v-for="t in terms" :key="t.id" :label="termLabel(t)" :value="t.id" />
        </el-select>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>&nbsp;New category
        </el-button>
      </div>
    </div>
    <el-alert
      class="hint"
      type="info"
      :closable="false"
      title="Caps and weights are stored in the database and drive the score formula: min(approved points, cap) × weight."
    />
    <el-table :data="categories" v-loading="loading" border stripe empty-text="No categories in this term yet">
      <el-table-column prop="sortOrder" label="#" width="60" />
      <el-table-column prop="name" label="Name" />
      <el-table-column prop="description" label="Description" />
      <el-table-column prop="termLabel" label="Term" width="200" />
      <el-table-column prop="pointsCap" label="Points cap" width="110" />
      <el-table-column prop="weight" label="Weight" width="100" />
      <el-table-column label="Actions" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
          <el-button link type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="`${editingId === null ? 'New category' : 'Edit category'} — ${selectedTermLabel()}`"
      width="460px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" placeholder="e.g. Volunteer Service" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="optional" />
        </el-form-item>
        <el-form-item label="Points cap" prop="pointsCap">
          <el-input-number v-model="form.pointsCap" :min="0" :precision="2" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="Weight" prop="weight">
          <el-input-number v-model="form.weight" :min="0" :precision="4" :step="0.5" style="width: 100%" />
        </el-form-item>
        <el-form-item label="Sort order">
          <el-input-number v-model="form.sortOrder" :min="0" :precision="0" :step="1" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save</el-button>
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

.hint {
  margin-bottom: 12px;
}
</style>
