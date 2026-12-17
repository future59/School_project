import { defineStore } from 'pinia'
import { login as apiLogin, getMe as apiGetMe } from '../api/auth'

// localStorage can be unavailable or contain bad data - never crash on it.
function readStoredValue(key) {
  try {
    return localStorage.getItem(key) || ''
  } catch {
    return ''
  }
}

function readStoredUser() {
  try {
    const raw = localStorage.getItem('user')
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: readStoredValue('token'),
    user: readStoredUser(),
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    role: (state) => state.user?.role || '',
  },
  actions: {
    // Log in and remember the session (token + user) for page refreshes.
    async login(username, password) {
      const res = await apiLogin({ username, password })
      this.token = res.data.token
      this.user = {
        id: res.data.id,
        username: res.data.username,
        realName: res.data.realName,
        role: res.data.role,
      }
      localStorage.setItem('token', this.token)
      localStorage.setItem('user', JSON.stringify(this.user))
    },
    // Refresh the user info from the backend (after a page refresh).
    async fetchMe() {
      const res = await apiGetMe()
      this.user = res.data
      localStorage.setItem('user', JSON.stringify(this.user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    },
  },
})
