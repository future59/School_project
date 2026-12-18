<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getClasses, createClass, updateClass, deleteClass, getMajors, getUsers,
} from '../api/org'

const classes = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ name: '', majorId: null, advisorId: null, classRepId: null })
const saving = ref(false)

const majorOptions = ref([])
const advisorOptions = ref([])
const repOptions = ref([])

const rules = {
  name: [{ required: true, message: 'Name is required', trigger: 'blur' }],
  majorId: [{ required: true, message: 'Major is required', trigger: 'change' }],
}

const userLabel = (u) => `${u.realName} (${u.username})`

async function load() {
  loading.value = true
  try {
    classes.value = (await getClasses()).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  try {
    if (majorOptions.value.length === 0) majorOptions.value = (await getMajors()).data
    if (advisorOptions.value.length === 0) advisorOptions.value = (await getUsers({ role: 'ADVISOR' })).data
    if (repOptions.value.length === 0) repOptions.value = (await getUsers({ role: 'CLASS_REP' })).data
  } catch {
    // the axios interceptor already showed the error
  }
}

async function openCreate() {
  editingId.value = null
  form.name = ''
  form.majorId = null
  form.advisorId = null
  form.classRepId = null
  await loadOptions()
  dialogVisible.value = true
}

async function openEdit(row) {
  editingId.value = row.id
  form.name = row.name
  form.majorId = row.majorId
  form.advisorId = row.advisorId
  form.classRepId = row.classRepId
  await loadOptions()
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
      await createClass({ ...form })
    } else {
      await updateClass(editingId.value, { ...form })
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
    await ElMessageBox.confirm(`Delete class "${row.name}"?`, 'Confirm', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteClass(row.id)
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
      <h2>Classes</h2>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>&nbsp;New class
      </el-button>
    </div>
    <el-table :data="classes" v-loading="loading" border stripe empty-text="No classes yet">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="Name" />
      <el-table-column prop="majorName" label="Major" />
      <el-table-column prop="advisorName" label="Advisor" />
      <el-table-column prop="classRepName" label="Class rep" />
      <el-table-column label="Actions" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
          <el-button link type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId === null ? 'New class' : 'Edit class'"
      width="460px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" placeholder="e.g. CS Class 1" />
        </el-form-item>
        <el-form-item label="Major" prop="majorId">
          <el-select v-model="form.majorId" placeholder="Choose a major" style="width: 100%">
            <el-option v-for="m in majorOptions" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Advisor">
          <el-select v-model="form.advisorId" placeholder="Unassigned" clearable style="width: 100%">
            <el-option v-for="u in advisorOptions" :key="u.id" :label="userLabel(u)" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Class rep">
          <el-select v-model="form.classRepId" placeholder="Unassigned" clearable style="width: 100%">
            <el-option v-for="u in repOptions" :key="u.id" :label="userLabel(u)" :value="u.id" />
          </el-select>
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
