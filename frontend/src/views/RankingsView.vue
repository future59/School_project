<script setup>
import { computed, onMounted, ref } from 'vue'
import { getClassRanking, getMajorRanking, exportClassRanking } from '../api/score'
import { getClasses, getMajors } from '../api/org'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()

const activeTab = ref('class')
const classes = ref([])
const majors = ref([])
const selectedClassId = ref(null)
const selectedMajorId = ref(null)
const rows = ref([])
const loading = ref(false)

const myClasses = computed(() =>
  auth.role === 'ADMIN'
    ? classes.value
    : auth.role === 'ADVISOR'
      ? classes.value.filter((c) => c.advisorId === auth.user?.id)
      : classes.value.filter((c) => c.id === auth.user?.classId)
)

async function loadOptions() {
  try {
    classes.value = (await getClasses()).data
    majors.value = (await getMajors()).data
    if (selectedClassId.value === null && myClasses.value.length) {
      selectedClassId.value = myClasses.value[0].id
    }
    if (selectedMajorId.value === null && majors.value.length) {
      selectedMajorId.value = majors.value[0].id
    }
  } catch {
    // the axios interceptor already showed the error
  }
}

async function load() {
  if (activeTab.value === 'class' && selectedClassId.value !== null) {
    loading.value = true
    try {
      rows.value = (await getClassRanking(selectedClassId.value)).data
    } catch {
      // the axios interceptor already showed the error
    } finally {
      loading.value = false
    }
  } else if (activeTab.value === 'major' && selectedMajorId.value !== null) {
    loading.value = true
    try {
      rows.value = (await getMajorRanking(selectedMajorId.value)).data
    } catch {
      // the axios interceptor already showed the error
    } finally {
      loading.value = false
    }
  }
}

function onTabChange() {
  load()
}

onMounted(async () => {
  await loadOptions()
  await load()
})
</script>

<template>
  <div>
    <div class="toolbar">
      <h2>Rankings</h2>
      <el-tabs v-model="activeTab" class="tabs" @tab-change="onTabChange">
        <el-tab-pane label="By class" name="class" />
        <el-tab-pane label="By major" name="major" />
      </el-tabs>
    </div>

    <div class="selector">
      <el-select
        v-if="activeTab === 'class'"
        v-model="selectedClassId"
        style="width: 280px"
        @change="load"
      >
        <el-option v-for="c in myClasses" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select
        v-else
        v-model="selectedMajorId"
        style="width: 280px"
        @change="load"
      >
        <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
      </el-select>
      <el-button
        v-if="activeTab === 'class' && selectedClassId !== null"
        type="primary"
        plain
        class="export-button"
        @click="exportClassRanking(selectedClassId)"
      >
        Export Excel
      </el-button>
    </div>

    <!-- Top-3 podium -->
    <el-row v-if="rows.length" :gutter="12" class="podium">
      <el-col v-for="r in rows.slice(0, 3)" :key="r.rank" :span="8">
        <div class="podium-card" :class="`rank-${r.rank}`">
          <div class="medal">{{ ['🥇', '🥈', '🥉'][r.rank - 1] }}</div>
          <div class="podium-name">{{ r.studentName }}</div>
          <div class="podium-total">{{ r.total }}</div>
        </div>
      </el-col>
    </el-row>

    <el-table :data="rows" v-loading="loading" border stripe empty-text="No students in this scope yet">
      <el-table-column prop="rank" label="Rank" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.rank <= 3" :type="['', 'danger', 'warning', 'success'][row.rank]" effect="dark">
            {{ row.rank }}
          </el-tag>
          <span v-else>{{ row.rank }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="studentNo" label="Student no." width="130" />
      <el-table-column prop="studentName" label="Student" />
      <el-table-column prop="baseScore" label="Base" width="90" />
      <el-table-column prop="bonusPoints" label="Bonus" width="90" />
      <el-table-column prop="deductions" label="Deductions" width="110" />
      <el-table-column label="Total" width="110">
        <template #default="{ row }">
          <b>{{ row.total }}</b>
        </template>
      </el-table-column>
    </el-table>

    <el-alert
      class="hint"
      type="info"
      :closable="false"
      title="Ties are broken by design decision D3: total desc, base desc, deductions asc, student number asc; ranks are sequential."
    />
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 4px;
}

.tabs {
  min-width: 240px;
}

.selector {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
}

.podium {
  margin-bottom: 12px;
}

.podium-card {
  background: #fff;
  border: 1px solid #e8eaee;
  border-radius: 10px;
  padding: 16px;
  text-align: center;
}

.rank-1 {
  border-top: 3px solid #f7ba2a;
}

.rank-2 {
  border-top: 3px solid #c0c4cc;
}

.rank-3 {
  border-top: 3px solid #cd7f32;
}

.medal {
  font-size: 28px;
}

.podium-name {
  font-weight: 600;
  color: #1f2d3d;
  margin: 4px 0;
}

.podium-total {
  font-size: 20px;
  font-weight: 700;
  color: #409eff;
}

.hint {
  margin-top: 12px;
}
</style>
