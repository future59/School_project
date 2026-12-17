<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

// Every menu entry says which roles may see it. The sidebar filters by the
// current role - this is only convenience. Real permission checks happen
// on the backend for every endpoint (hiding a button is not security).
const allMenus = [
  { path: '/', title: 'Home', roles: ['STUDENT', 'CLASS_REP', 'ADVISOR', 'ADMIN'] },
  { path: '/my-applications', title: 'My Applications', roles: ['STUDENT', 'CLASS_REP'] },
  { path: '/my-scores', title: 'My Scores', roles: ['STUDENT', 'CLASS_REP'] },
  { path: '/first-review', title: 'First Review', roles: ['CLASS_REP'] },
  { path: '/second-review', title: 'Second Review', roles: ['ADVISOR'] },
  { path: '/base-scores', title: 'Base Scores', roles: ['ADVISOR', 'ADMIN'] },
  { path: '/deductions', title: 'Deductions', roles: ['ADVISOR', 'ADMIN'] },
  { path: '/rankings', title: 'Rankings', roles: ['CLASS_REP', 'ADVISOR', 'ADMIN'] },
  { path: '/majors', title: 'Majors', roles: ['ADMIN'] },
  { path: '/classes', title: 'Classes', roles: ['ADMIN'] },
  { path: '/users', title: 'Users', roles: ['ADMIN'] },
  { path: '/categories', title: 'Categories & Rules', roles: ['ADMIN'] },
]

const menus = computed(() => allMenus.filter((m) => m.roles.includes(auth.role)))

function logout() {
  auth.logout()
  router.push('/login')
}
</script>

<template>
  <el-container class="layout">
    <el-aside width="220px">
      <div class="brand">Evaluation System</div>
      <el-menu
        router
        :default-active="route.path"
        background-color="#1f2d3d"
        text-color="#cfd8e3"
        active-text-color="#409eff"
        class="menu"
      >
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
          {{ m.title }}
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span>{{ auth.user?.realName }} ({{ auth.user?.role }})</span>
        <el-button link type="primary" @click="logout">Log out</el-button>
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

.el-aside {
  background-color: #1f2d3d;
}

.brand {
  color: #fff;
  font-weight: 600;
  padding: 16px;
  font-size: 16px;
}

.menu {
  border-right: none;
}

.header {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  border-bottom: 1px solid #e4e7ed;
  background-color: #fff;
}

.main {
  background-color: #f0f2f5;
}
</style>
