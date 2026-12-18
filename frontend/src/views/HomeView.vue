<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { getDashboard } from '../api/dashboard'
import { getMyApplications } from '../api/application'
import { getMyScore } from '../api/score'
import { statusMeta } from '../utils/status'
import EChart from '../components/EChart.vue'

const router = useRouter()
const auth = useAuthStore()
// Managers get the full dashboard; students get a personal mini-dashboard.
const isManager = computed(() => ['ADMIN', 'ADVISOR'].includes(auth.role))

const today = new Date().toLocaleDateString(undefined, {
  year: 'numeric', month: 'long', day: 'numeric', weekday: 'long',
})

const dashboard = ref(null)
const myApplications = ref([])
const myScore = ref(null)

const pieOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{
    name: 'Status',
    type: 'pie',
    radius: ['35%', '65%'],
    data: (dashboard.value?.byStatus ?? []).map((s) => ({
      name: statusMeta(s.status).label,
      value: s.count,
    })),
    label: { formatter: '{b}: {c}' },
  }],
}))

const categoryOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 40, right: 20, bottom: 70 },
  xAxis: {
    type: 'category',
    data: (dashboard.value?.byCategory ?? []).map((c) => c.categoryName),
    axisLabel: { rotate: 20 },
  },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{
    name: 'Applications',
    type: 'bar',
    data: (dashboard.value?.byCategory ?? []).map((c) => c.count),
    itemStyle: { color: '#409eff' },
  }],
}))

const classOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 50, right: 20, bottom: 70 },
  xAxis: {
    type: 'category',
    data: (dashboard.value?.classAverages ?? []).map((c) => c.className),
    axisLabel: { rotate: 20 },
  },
  yAxis: { type: 'value' },
  series: [{
    name: 'Average total',
    type: 'bar',
    data: (dashboard.value?.classAverages ?? []).map((c) => Number(c.average)),
    itemStyle: { color: '#67c23a' },
    label: { show: true, position: 'top' },
  }],
}))

const myPieOption = computed(() => {
  const counts = {}
  for (const a of myApplications.value) {
    counts[a.status] = (counts[a.status] || 0) + 1
  }
  return {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      name: 'Status',
      type: 'pie',
      radius: ['35%', '65%'],
      data: Object.entries(counts).map(([k, v]) => ({ name: statusMeta(k).label, value: v })),
      label: { formatter: '{b}: {c}' },
    }],
  }
})

async function load() {
  if (isManager.value) {
    try {
      dashboard.value = (await getDashboard()).data
    } catch {
      // the axios interceptor already showed the error
    }
  } else {
    try {
      myApplications.value = (await getMyApplications()).data
      myScore.value = (await getMyScore()).data
    } catch {
      // the axios interceptor already showed the error
    }
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="greeting">
      <div>
        <h2>Welcome, {{ auth.user?.realName }}</h2>
        <span class="date">{{ today }}</span>
      </div>
      <!-- quick actions -->
      <div class="quick-actions">
        <template v-if="isManager && auth.role === 'ADVISOR'">
          <el-button type="primary" plain @click="router.push('/second-review')">
            <el-icon><Checked /></el-icon>&nbsp;Second Review
            <el-badge v-if="dashboard?.pendingSecond" :value="dashboard.pendingSecond" class="qa-badge" />
          </el-button>
        </template>
        <template v-else-if="!isManager">
          <el-button type="primary" @click="router.push('/my-applications')">
            <el-icon><Plus /></el-icon>&nbsp;New application
          </el-button>
        </template>
      </div>
    </div>

    <!-- ADMIN / ADVISOR dashboard -->
    <template v-if="isManager">
      <el-row :gutter="12" class="cards">
        <el-col :span="5">
          <div class="card"><div class="num">{{ dashboard?.studentCount ?? '–' }}</div><div class="lbl">Students</div></div>
        </el-col>
        <el-col :span="5">
          <div class="card"><div class="num">{{ dashboard?.applicationCount ?? '–' }}</div><div class="lbl">Applications</div></div>
        </el-col>
        <el-col :span="5">
          <div class="card"><div class="num">{{ dashboard?.pendingFirst ?? '–' }}</div><div class="lbl">Pending first review</div></div>
        </el-col>
        <el-col :span="5">
          <div class="card"><div class="num">{{ dashboard?.pendingSecond ?? '–' }}</div><div class="lbl">Pending second review</div></div>
        </el-col>
        <el-col :span="4">
          <div class="card"><div class="num">{{ dashboard?.approvedCount ?? '–' }}</div><div class="lbl">Approved</div></div>
        </el-col>
      </el-row>
      <el-row :gutter="12">
        <el-col :span="8">
          <el-card shadow="never">
            <template #header>Applications by status</template>
            <EChart :option="pieOption" />
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card shadow="never">
            <template #header>Applications by category</template>
            <EChart :option="categoryOption" />
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card shadow="never">
            <template #header>Average total per class</template>
            <EChart :option="classOption" />
          </el-card>
        </el-col>
      </el-row>
    </template>

    <!-- STUDENT / CLASS_REP mini dashboard -->
    <template v-else>
      <el-row :gutter="12">
        <el-col :span="10">
          <el-card shadow="never">
            <template #header>My applications by status</template>
            <EChart :option="myPieOption" />
          </el-card>
        </el-col>
        <el-col :span="14">
          <el-card shadow="never">
            <template #header>My score</template>
            <div class="score-big">{{ myScore?.total ?? '–' }}</div>
            <div class="score-sub">
              base {{ myScore?.baseScore ?? '–' }} + bonus points − deductions {{ myScore?.deductions ?? '–' }}
            </div>
            <div class="score-sub">Full breakdown on the My Scores page</div>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<style scoped>
.greeting {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}

.date {
  color: #909399;
  font-size: 13px;
}

.quick-actions {
  display: flex;
  gap: 8px;
}

.qa-badge {
  margin-left: 6px;
}

.cards {
  margin-bottom: 12px;
}

.card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 14px;
  text-align: center;
}

.num {
  font-size: 26px;
  font-weight: 700;
  color: #409eff;
}

.lbl {
  color: #909399;
  font-size: 12px;
}

.score-big {
  font-size: 40px;
  font-weight: 700;
  color: #409eff;
  text-align: center;
  margin: 24px 0 8px;
}

.score-sub {
  color: #909399;
  text-align: center;
  font-size: 13px;
  margin-bottom: 6px;
}
</style>
