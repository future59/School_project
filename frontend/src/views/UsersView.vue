<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getUsers, createUser, updateUser, resetUserPassword, getClasses,
} from '../api/org'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()

const users = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({
  username: '', realName: '', role: 'STUDENT', studentNo: '', classId: null, password: '', enabled: true,
})
const saving = ref(false)

const passwordDialogVisible = ref(false)
const passwordTarget = ref(null)
const passwordFormRef = ref()
const passwordForm = reactive({ password: '' })
const passwordSaving = ref(false)

const classOptions = ref([])
const roleOptions = ['STUDENT', 'CLASS_REP', 'ADVISOR', 'ADMIN']
const roleNeedsClass = computed(() => ['STUDENT', 'CLASS_REP'].includes(form.role))

const rules = {
  username: [{ required: true, message: 'Username is required', trigger: 'blur' }],
  realName: [{ required: true, message: 'Real name is required', trigger: 'blur' }],
  role: [{ required: true, message: 'Role is required', trigger: 'change' }],
  classId: [{ required: true, message: 'Class is required', trigger: 'change' }],
  password: [
    { required: true, message: 'Password is required', trigger: 'blur' },
    { min: 6, message: 'At least 6 characters', trigger: 'blur' },
  ],
}

const passwordRules = {
  password: [
    { required: true, message: 'Password is required', trigger: 'blur' },
    { min: 6, message: 'At least 6 characters', trigger: 'blur' },
  ],
}

async function load() {
  loading.value = true
  try {
    users.value = (await getUsers()).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

async function loadClasses() {
  try {
    if (classOptions.value.length === 0) classOptions.value = (await getClasses()).data
  } catch {
    // the axios interceptor already showed the error
  }
}

function onRoleChange() {
  if (!roleNeedsClass.value) form.classId = null
}

async function openCreate() {
  editingId.value = null
  form.username = ''
  form.realName = ''
  form.role = 'STUDENT'
  form.studentNo = ''
  form.classId = null
  form.password = ''
  form.enabled = true
  await loadClasses()
  dialogVisible.value = true
}

async function openEdit(row) {
  editingId.value = row.id
  form.username = row.username
  form.realName = row.realName
  form.role = row.role
  form.studentNo = row.studentNo
  form.classId = row.classId
  form.password = ''
  form.enabled = row.enabled
  await loadClasses()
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
      await createUser({ ...form })
    } else {
      await updateUser(editingId.value, {
        realName: form.realName,
        role: form.role,
        studentNo: form.studentNo,
        classId: form.classId,
        enabled: form.enabled,
      })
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

async function toggleEnabled(row) {
  try {
    await updateUser(row.id, {
      realName: row.realName,
      role: row.role,
      studentNo: row.studentNo,
      classId: row.classId,
      enabled: !row.enabled,
    })
    ElMessage.success(row.enabled ? 'User disabled' : 'User enabled')
    load()
  } catch {
    // the axios interceptor already showed the error
  }
}

function openResetPassword(row) {
  passwordTarget.value = row
  passwordForm.password = ''
  passwordDialogVisible.value = true
}

async function savePassword() {
  let valid = true
  try {
    await passwordFormRef.value.validate()
  } catch {
    valid = false
  }
  if (!valid) return
  passwordSaving.value = true
  try {
    await resetUserPassword(passwordTarget.value.id, { ...passwordForm })
    ElMessage.success('Password reset')
    passwordDialogVisible.value = false
  } catch {
    // the axios interceptor already showed the error
  } finally {
    passwordSaving.value = false
  }
}

async function confirmToggle(row) {
  const action = row.enabled ? 'disable' : 'enable'
  try {
    await ElMessageBox.confirm(`Really ${action} user "${row.username}"?`, 'Confirm', { type: 'warning' })
  } catch {
    return
  }
  await toggleEnabled(row)
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <h2>Users</h2>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>&nbsp;New user
      </el-button>
    </div>
    <el-table :data="users" v-loading="loading" border stripe empty-text="No users yet">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="Username" />
      <el-table-column prop="realName" label="Real name" />
      <el-table-column prop="role" label="Role" width="120">
        <template #default="{ row }">
          <el-tag :type="row.role === 'ADMIN' ? 'danger' : row.role === 'ADVISOR' ? 'warning' : 'primary'">
            {{ row.role }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="studentNo" label="Student no." />
      <el-table-column prop="className" label="Class" />
      <el-table-column label="Status" width="100">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? 'Enabled' : 'Disabled' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="Actions" width="250">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
          <el-button link @click="openResetPassword(row)">Reset password</el-button>
          <el-tooltip
            :disabled="row.id !== auth.user?.id"
            content="You cannot disable your own account"
            placement="top"
          >
            <span>
              <el-button
                link
                :type="row.enabled ? 'danger' : 'success'"
                :disabled="row.id === auth.user?.id"
                @click="confirmToggle(row)"
              >
                {{ row.enabled ? 'Disable' : 'Enable' }}
              </el-button>
            </span>
          </el-tooltip>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId === null ? 'New user' : 'Edit user'"
      width="460px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item v-if="editingId === null" label="Username" prop="username">
          <el-input v-model="form.username" placeholder="e.g. stu9" />
        </el-form-item>
        <el-form-item label="Real name" prop="realName">
          <el-input v-model="form.realName" placeholder="e.g. Li Hua" />
        </el-form-item>
        <el-form-item label="Role" prop="role">
          <el-select v-model="form.role" style="width: 100%" @change="onRoleChange">
            <el-option v-for="r in roleOptions" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="Student no.">
          <el-input v-model="form.studentNo" placeholder="optional" />
        </el-form-item>
        <el-form-item v-if="roleNeedsClass" label="Class" prop="classId">
          <el-select v-model="form.classId" placeholder="Choose a class" style="width: 100%">
            <el-option v-for="c in classOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="editingId === null" label="Password" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="at least 6 characters" />
        </el-form-item>
        <el-form-item v-if="editingId !== null" label="Enabled">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="passwordDialogVisible"
      :title="`Reset password for ${passwordTarget?.username || ''}`"
      width="420px"
    >
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="110px">
        <el-form-item label="New password" prop="password">
          <el-input v-model="passwordForm.password" type="password" show-password placeholder="at least 6 characters" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordDialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="passwordSaving" @click="savePassword">Reset</el-button>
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
