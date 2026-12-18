import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import MainLayout from '../layout/MainLayout.vue'
import LoginView from '../views/LoginView.vue'
import HomeView from '../views/HomeView.vue'
import PlaceholderView from '../views/PlaceholderView.vue'
import MajorsView from '../views/MajorsView.vue'
import ClassesView from '../views/ClassesView.vue'
import UsersView from '../views/UsersView.vue'
import CategoriesView from '../views/CategoriesView.vue'
import MyApplicationsView from '../views/MyApplicationsView.vue'
import FirstReviewView from '../views/FirstReviewView.vue'
import SecondReviewView from '../views/SecondReviewView.vue'
import MyScoresView from '../views/MyScoresView.vue'
import BaseScoresView from '../views/BaseScoresView.vue'
import DeductionsView from '../views/DeductionsView.vue'
import RankingsView from '../views/RankingsView.vue'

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
      { path: 'my-applications', component: MyApplicationsView, meta: { title: 'My Applications', roles: ['STUDENT', 'CLASS_REP'] } },
      { path: 'my-scores', component: MyScoresView, meta: { title: 'My Scores', roles: ['STUDENT', 'CLASS_REP'] } },
      { path: 'first-review', component: FirstReviewView, meta: { title: 'First Review', roles: ['CLASS_REP'] } },
      { path: 'second-review', component: SecondReviewView, meta: { title: 'Second Review', roles: ['ADVISOR'] } },
      { path: 'base-scores', component: BaseScoresView, meta: { title: 'Base Scores', roles: ['ADVISOR', 'ADMIN'] } },
      { path: 'deductions', component: DeductionsView, meta: { title: 'Deductions', roles: ['ADVISOR', 'ADMIN'] } },
      { path: 'rankings', component: RankingsView, meta: { title: 'Rankings', roles: ['CLASS_REP', 'ADVISOR', 'ADMIN'] } },
      { path: 'majors', component: MajorsView, meta: { title: 'Majors', roles: ['ADMIN'] } },
      { path: 'classes', component: ClassesView, meta: { title: 'Classes', roles: ['ADMIN'] } },
      { path: 'users', component: UsersView, meta: { title: 'Users', roles: ['ADMIN'] } },
      { path: 'categories', component: CategoriesView, meta: { title: 'Categories & Rules', roles: ['ADMIN'] } },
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
    // remember where the user wanted to go; login sends them back there
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.roles && !to.meta.roles.includes(auth.role)) {
    return '/'
  }
  return true
})

export default router
