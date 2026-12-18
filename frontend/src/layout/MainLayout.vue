<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useUiStore } from '../stores/ui'
import { getFirstQueue, getSecondQueue } from '../api/review'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const ui = useUiStore()

// Every menu entry says which roles may see it. The sidebar filters by the
// current role - this is only convenience. Real permission checks happen
// on the backend for every endpoint (hiding a button is not security).
const allMenus = [
  { path: '/', title: 'Home', icon: 'HomeFilled', roles: ['STUDENT', 'CLASS_REP', 'ADVISOR', 'ADMIN'] },
  { path: '/my-applications', title: 'My Applications', icon: 'Document', roles: ['STUDENT', 'CLASS_REP'] },
  { path: '/my-scores', title: 'My Scores', icon: 'DataLine', roles: ['STUDENT', 'CLASS_REP'] },
  { path: '/first-review', title: 'First Review', icon: 'View', roles: ['CLASS_REP'] },
  { path: '/second-review', title: 'Second Review', icon: 'Checked', roles: ['ADVISOR'] },
  { path: '/base-scores', title: 'Base Scores', icon: 'EditPen', roles: ['ADVISOR', 'ADMIN'] },
  { path: '/deductions', title: 'Deductions', icon: 'Minus', roles: ['ADVISOR', 'ADMIN'] },
  { path: '/rankings', title: 'Rankings', icon: 'Trophy', roles: ['CLASS_REP', 'ADVISOR', 'ADMIN'] },
  { path: '/majors', title: 'Majors', icon: 'OfficeBuilding', roles: ['ADMIN'] },
  { path: '/classes', title: 'Classes', icon: 'School', roles: ['ADMIN'] },
  { path: '/users', title: 'Users', icon: 'User', roles: ['ADMIN'] },
  { path: '/categories', title: 'Categories & Rules', icon: 'Setting', roles: ['ADMIN'] },
]

const menus = computed(() => allMenus.filter((m) => m.roles.includes(auth.role)))

// Pending-count badges for the review menus (fetched once per login page load).
const pendingFirst = ref(0)
const pendingSecond = ref(0)

function badgeFor(path) {
  if (path === '/first-review') return pendingFirst.value
  if (path === '/second-review') return pendingSecond.value
  return 0
}

onMounted(async () => {
  try {
    if (auth.role === 'CLASS_REP') {
      pendingFirst.value = (await getFirstQueue()).data.length
    } else if (auth.role === 'ADVISOR') {
      pendingSecond.value = (await getSecondQueue()).data.length
    }
  } catch {
    // badge is cosmetic - failures are ignored
  }
})

const initials = computed(() =>
  auth.user?.realName ? auth.user.realName.slice(0, 1).toUpperCase() : '?'
)

const roleColor = computed(() => {
  switch (auth.role) {
    case 'ADMIN': return '#f56c6c'
    case 'ADVISOR': return '#e6a23c'
    case 'CLASS_REP': return '#409eff'
    default: return '#67c23a'
  }
})

function handleCommand(command) {
  if (command === 'logout') {
    auth.logout()
    router.push('/login')
  }
}
</script>

<template>
  <el-container class="layout">
    <el-aside :width="ui.sidebarCollapsed ? '64px' : '230px'" class="aside">
      <div class="brand" :class="{ collapsed: ui.sidebarCollapsed }">
        <span class="brand-logo">🎓</span>
        <div v-if="!ui.sidebarCollapsed">
          <div class="brand-name">Evaluation System</div>
          <div class="brand-sub">Conduct Credit Management</div>
        </div>
      </div>
      <el-menu
        router
        :default-active="route.path"
        :collapse="ui.sidebarCollapsed"
        :collapse-transition="false"
        background-color="#1f2d3d"
        text-color="#cfd8e3"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
          <el-icon><component :is="m.icon" /></el-icon>
          <el-badge :value="badgeFor(m.path)" :hidden="badgeFor(m.path) === 0" class="badge">
            <span>{{ m.title }}</span>
          </el-badge>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-button link class="fold" @click="ui.toggleSidebar()">
            <el-icon :size="18"><component :is="ui.sidebarCollapsed ? 'Expand' : 'Fold'" /></el-icon>
          </el-button>
          <span class="header-title">{{ route.meta.title || 'Home' }}</span>
        </div>
        <div class="header-right">
          <el-button link class="theme-toggle" @click="ui.toggleTheme()">
            <el-icon :size="18"><component :is="ui.theme === 'dark' ? 'Sunny' : 'Moon'" /></el-icon>
          </el-button>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-chip">
              <span class="avatar" :style="{ background: roleColor }">{{ initials }}</span>
              <span class="user-name">{{ auth.user?.realName }}</span>
              <span class="user-role">{{ auth.user?.role }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  {{ auth.user?.username }} · {{ auth.user?.role }}
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon> Log out
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout {
  min-height: 100vh;
}

.aside {
  background-color: #1f2d3d;
  transition: width 0.2s ease;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 16px 14px;
  min-height: 64px;
}

.brand.collapsed {
  justify-content: center;
  padding: 18px 0 14px;
}

.brand-logo {
  font-size: 26px;
}

.brand-name {
  color: #fff;
  font-weight: 700;
  font-size: 15px;
  line-height: 1.3;
}

.brand-sub {
  color: #8492a6;
  font-size: 11px;
}

.menu {
  border-right: none;
  padding: 0 6px;
}

.badge {
  display: block;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #e4e7ed;
  background-color: #fff;
  padding: 0 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 6px;
}

.fold,
.theme-toggle {
  color: #606266;
  font-size: 16px;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 14px;
}

.user-name {
  font-weight: 600;
  color: #303133;
}

.user-role {
  color: #909399;
  font-size: 12px;
}

.main {
  background-color: #f0f2f5;
  padding: 20px;
}
</style>
