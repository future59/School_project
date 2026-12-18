<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getBaseScores, upsertBaseScore, importBaseScores, downloadBaseScoreTemplate,
} from '../api/score'
import { getClasses } from '../api/org'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()

const classes = ref([])
const selectedClassId = ref(null)
const rows = ref([])
const loading = ref(false)

// My classes: the advisor only sees their assigned classes (D4).
const myClasses = computed(() =>
  auth.role === 'ADMIN'
    ? classes.value
    : classes.value.filter((c) => c.advisorId === auth.user?.id)
)

const dialogVisible = ref(false)
const editing = ref(null)
const scoreInput = ref(0)
const saving = ref(false)

const importDialogVisible = ref(false)
const importResult = ref(null)
const uploading = ref(false)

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
    rows.value = (await getBaseScores(selectedClassId.value)).data
  } catch {
    // the axios interceptor already showed the error
  } finally {
    loading.value = false
  }
}

function onClassChange() {
  load()
}

function openEdit(row) {
  editing.value = row
  scoreInput.value = row.score == null ? 0 : Number(row.score)
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  try {
    await upsertBaseScore(editing.value.studentId, { score: scoreInput.value })
    ElMessage.success('Saved')
    dialogVisible.value = false
    load()
  } catch {
    // the axios interceptor already showed the error
  } finally {
    saving.value = false
  }
}

async function handleImport(options) {
  uploading.value = true
  try {
    importResult.value = (await importBaseScores(selectedClassId.value, options.file)).data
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
      <h2>Base Scores</h2>
      <div class="actions">
        <el-select v-model="selectedClassId" style="width: 260px" @change="onClassChange">
          <el-option v-for="c in myClasses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-button @click="downloadBaseScoreTemplate">Download template</el-button>
        <el-upload :show-file-list="false" :http-request="handleImport" accept=".xlsx" :disabled="uploading">
          <el-button :loading="uploading" type="primary" plain>Import Excel</el-button>
        </el-upload>
      </div>
    </div>

    <el-alert
      class="hint"
      type="info"
      :closable="false"
      title="One base score (0–100) per student for the active term. The Excel template has two columns: studentNo, score."
    />

    <el-table :data="rows" v-loading="loading" border stripe empty-text="No students in this class yet">
      <el-table-column prop="studentNo" label="Student no." width="130" />
      <el-table-column prop="studentName" label="Student" />
      <el-table-column prop="score" label="Base score" width="140">
        <template #default="{ row }">{{ row.score ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="enteredByName" label="Entered by" width="140" />
      <el-table-column prop="updatedAt" label="Last changed" width="170">
        <template #default="{ row }">{{ row.updatedAt?.replace('T', ' ') }}</template>
      </el-table-column>
      <el-table-column label="Actions" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">
            {{ row.score == null ? 'Enter' : 'Edit' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="`Base score — ${editing?.studentName || ''}`" v-model="dialogVisible" width="400px">
      <el-input-number v-model="scoreInput" :min="0" :max="100" :precision="2" :step="1" style="width: 100%" />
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
