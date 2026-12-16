import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import MainLayout from '../layout/MainLayout.vue'
import LoginView from '../views/LoginView.vue'
import HomeView from '../views/HomeView.vue'
import PlaceholderView from '../views/PlaceholderView.vue'

// Placeholder route factory: real pages replace these in their stages.
const placeholder = (title, stage, roles) => ({
  component: PlaceholderView,
  meta: { title, stage, roles },
})

const routes = [
  { path: '/login', name: 'login', component: LoginView },
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: '', name: 'home', component: HomeView },
      { path: 'my-applications', ...placeholder('My Applications', 6, ['STUDENT', 'CLASS_REP']) },
      { path: 'my-scores', ...placeholder('My Scores', 8, ['STUDENT', 'CLASS_REP']) },
      { path: 'first-review', ...placeholder('First Review', 7, ['CLASS_REP']) },
      { path: 'second-review', ...placeholder('Second Review', 7, ['ADVISOR']) },
      { path: 'base-scores', ...placeholder('Base Scores', 8, ['ADVISOR', 'ADMIN']) },
      { path: 'deductions', ...placeholder('Deductions', 8, ['ADVISOR', 'ADMIN']) },
      { path: 'majors', ...placeholder('Majors', 4, ['ADMIN']) },
      { path: 'classes', ...placeholder('Classes', 4, ['ADMIN']) },
      { path: 'users', ...placeholder('Users', 4, ['ADMIN']) },
      { path: 'categories', ...placeholder('Categories & Rules', 5, ['ADMIN']) },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// Global guard: no token -> /login; logged in but wrong role -> home.
// (Convenience only - the backend enforces the real permission checks.)
router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.path === '/login') {
    return auth.isLoggedIn ? '/' : true
  }
  if (!auth.isLoggedIn) {
    return '/login'
  }
  if (to.meta.roles && !to.meta.roles.includes(auth.role)) {
    return '/'
  }
  return true
})

export default router
