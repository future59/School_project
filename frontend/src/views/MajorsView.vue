<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMajors, createMajor, updateMajor, deleteMajor } from '../api/org'

const majors = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ name: '', code: '' })
const saving = ref(false)

const rules = {
  name: [{ required: true, message: 'Name is required', trigger: 'blur' }],
  code: [{ required: true, message: 'Code is required', trigger: 'blur' }],
}

async function load() {
  loading.value = true
  try {
    majors.value = (await getMajors()).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.name = ''
  form.code = ''
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.name = row.name
  form.code = row.code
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
    if (editingId.value === null) {
      await createMajor({ ...form })
    } else {
      await updateMajor(editingId.value, { ...form })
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
    await ElMessageBox.confirm(`Delete major "${row.name}"?`, 'Confirm', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteMajor(row.id)
    ElMessage.success('Deleted')
    load()
  } catch {
    // the axios interceptor already showed the error
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <h2>Majors</h2>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>&nbsp;New major
      </el-button>
    </div>
    <el-table :data="majors" v-loading="loading" border stripe empty-text="No majors yet — create the first one">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="code" label="Code" width="120" />
      <el-table-column prop="name" label="Name" />
      <el-table-column label="Actions" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
          <el-button link type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId === null ? 'New major' : 'Edit major'"
      width="420px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="Code" prop="code">
          <el-input v-model="form.code" placeholder="e.g. CS" />
        </el-form-item>
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" placeholder="e.g. Computer Science" />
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
</style>
