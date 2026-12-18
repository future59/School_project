<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDeductions, createDeduction, deleteDeduction, importDeductions,
  downloadDeductionTemplate, getClassStudents,
} from '../api/score'
import { getClasses } from '../api/org'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()

const classes = ref([])
const selectedClassId = ref(null)
const rows = ref([])
const loading = ref(false)
const students = ref([])

const myClasses = computed(() =>
  auth.role === 'ADMIN'
    ? classes.value
    : classes.value.filter((c) => c.advisorId === auth.user?.id)
)

const dialogVisible = ref(false)
const formRef = ref()
const form = reactive({ studentId: null, amount: 0, reason: '' })
const saving = ref(false)

const importDialogVisible = ref(false)
const importResult = ref(null)
const uploading = ref(false)

const rules = {
  studentId: [{ required: true, message: 'Student is required', trigger: 'change' }],
  amount: [{ required: true, message: 'Amount is required', trigger: 'blur' }],
  reason: [{ required: true, message: 'Reason is required', trigger: 'blur' }],
}

async function loadClasses() {
  try {
    classes.value = (await getClasses()).data
    if (selectedClassId.value === null && myClasses.value.length) {
      selectedClassId.value = myClasses.value[0].id
    }
  } catch {
    // the axios interceptor already showed the error
  }
}

async function load() {
  if (selectedClassId.value === null) return
  loading.value = true
  try {
    rows.value = (await getDeductions(selectedClassId.value)).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

function onClassChange() {
  load()
}

async function openCreate() {
  form.studentId = null
  form.amount = 0
  form.reason = ''
  try {
    students.value = (await getClassStudents(selectedClassId.value)).data
  } catch {
    // the axios interceptor already showed the error
  }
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
    await createDeduction({ ...form })
    ElMessage.success('Deduction saved')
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
    await ElMessageBox.confirm(
      `Delete the deduction of ${row.studentName} (${row.amount}, "${row.reason}")?`,
      'Confirm',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await deleteDeduction(row.id)
    ElMessage.success('Deleted')
    load()
  } catch {
    // the axios interceptor already showed the error
  }
}

async function handleImport(options) {
  uploading.value = true
  try {
    importResult.value = (await importDeductions(selectedClassId.value, options.file)).data
    importDialogVisible.value = true
    load()
  } catch {
    // the axios interceptor already showed the error
  } finally {
    uploading.value = false
  }
}

onMounted(async () => {
  await loadClasses()
  await load()
})
</script>

<template>
  <div>
    <div class="toolbar">
      <h2>Deductions</h2>
      <div class="actions">
        <el-select v-model="selectedClassId" style="width: 260px" @change="onClassChange">
          <el-option v-for="c in myClasses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-button @click="downloadDeductionTemplate">Download template</el-button>
        <el-upload :show-file-list="false" :http-request="handleImport" accept=".xlsx" :disabled="uploading">
          <el-button :loading="uploading" plain>Import Excel</el-button>
        </el-upload>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>&nbsp;New deduction
        </el-button>
      </div>
    </div>

    <el-alert
      class="hint"
      type="info"
      :closable="false"
      title="Deductions are subtracted in the formula. The Excel template has three columns: studentNo, amount, reason."
    />

    <el-table :data="rows" v-loading="loading" border stripe empty-text="No deductions in this class yet">
      <el-table-column prop="studentNo" label="Student no." width="130" />
      <el-table-column prop="studentName" label="Student" />
      <el-table-column prop="amount" label="Amount" width="100" />
      <el-table-column prop="reason" label="Reason" />
      <el-table-column prop="enteredByName" label="Entered by" width="130" />
      <el-table-column prop="createdAt" label="Created" width="170">
        <template #default="{ row }">{{ row.createdAt?.replace('T', ' ') }}</template>
      </el-table-column>
      <el-table-column label="Actions" width="100">
        <template #default="{ row }">
          <el-button link type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="New deduction" width="440px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="Student" prop="studentId">
          <el-select v-model="form.studentId" placeholder="Choose a student" style="width: 100%">
            <el-option
              v-for="s in students"
              :key="s.id"
              :label="`${s.studentNo} — ${s.realName}`"
              :value="s.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="Amount" prop="amount">
          <el-input-number v-model="form.amount" :min="0.01" :precision="2" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="Reason" prop="reason">
          <el-input v-model="form.reason" type="textarea" :rows="2" placeholder="e.g. Late to class" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save</el-button>
      </template>
    </el-dialog>

    <el-dialog title="Import result" v-model="importDialogVisible" width="460px">
      <template v-if="importResult">
        <p><b>{{ importResult.imported }}</b> row(s) imported.</p>
        <template v-if="importResult.errors.length">
          <el-alert :title="`${importResult.errors.length} row(s) skipped`" type="warning" :closable="false" />
          <ul class="errors">
            <li v-for="(e, i) in importResult.errors" :key="i">{{ e }}</li>
          </ul>
        </template>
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
  align-items: center;
}

.hint {
  margin-bottom: 12px;
}

.errors {
  color: #e6a23c;
  padding-left: 20px;
}
</style>
