import { defineStore } from 'pinia'

// UI preferences (dark mode, sidebar state) - remembered in localStorage,
// never crashes if storage is unavailable.
function readTheme() {
  try {
    return localStorage.getItem('theme') === 'dark' ? 'dark' : 'light'
  } catch {
    return 'light'
  }
}

function readCollapsed() {
  try {
    return localStorage.getItem('sidebarCollapsed') === '1'
  } catch {
    return false
  }
}

export const useUiStore = defineStore('ui', {
  state: () => ({
    theme: readTheme(),
    sidebarCollapsed: readCollapsed(),
  }),
  actions: {
    toggleTheme() {
      this.theme = this.theme === 'dark' ? 'light' : 'dark'
      try {
        localStorage.setItem('theme', this.theme)
      } catch {
        // ignore
      }
    },
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed
      try {
        localStorage.setItem('sidebarCollapsed', this.sidebarCollapsed ? '1' : '0')
      } catch {
        // ignore
      }
    },
  },
})
