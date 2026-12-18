<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const errorMessage = ref('')

// Demo accounts shown on the brand panel - click one to fill the form.
const demoAccounts = [
  { username: 'admin', label: 'Admin', icon: '🛡' },
  { username: 'advisor1', label: 'Advisor', icon: '📋' },
  { username: 'rep1', label: 'Class rep', icon: '🗳' },
  { username: 'stu1', label: 'Student', icon: '🎓' },
]

function fillDemo(username) {
  form.username = username
  form.password = '123456'
  errorMessage.value = ''
}

// Remember the last username (local convenience only).
onMounted(() => {
  try {
    form.username = localStorage.getItem('lastUsername') || ''
  } catch {
    // localStorage may be unavailable - ignore
  }
})

async function submit() {
  errorMessage.value = ''
  loading.value = true
  try {
    await auth.login(form.username, form.password)
    try {
      localStorage.setItem('lastUsername', form.username)
    } catch {
      // ignore
    }
    // back to the page the user originally wanted (if any)
    router.push(route.query.redirect || '/')
  } catch (error) {
    errorMessage.value = error.message || 'Login failed'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <!-- Brand panel -->
    <div class="brand-panel">
      <div class="blob blob-a" />
      <div class="blob blob-b" />
      <div class="blob blob-c" />
      <div class="brand-content">
        <div class="brand-head">
          <span class="brand-logo">🎓</span>
          <span class="brand-name">Evaluation System</span>
        </div>
        <h1 class="brand-title">
          Student Comprehensive<br />Evaluation &amp; Conduct Credit
        </h1>
        <p class="brand-tagline">
          Apply with proof → two-level review → automatic scoring, rankings and Excel exports.
        </p>
        <ul class="features">
          <li><span class="f-icon">📄</span> Applications with attachments &amp; live status</li>
          <li><span class="f-icon">🔍</span> Two-level review with immutable history</li>
          <li><span class="f-icon">🧮</span> Database-driven scoring rules &amp; D3 rankings</li>
        </ul>
        <div class="demo-box">
          <div class="demo-title">Demo accounts — click to fill</div>
          <div class="demo-row">
            <button
              v-for="d in demoAccounts"
              :key="d.username"
              class="demo-chip"
              type="button"
              @click="fillDemo(d.username)"
            >
              <span>{{ d.icon }}</span>{{ d.label }}
            </button>
          </div>
          <div class="demo-hint">password for all: 123456</div>
        </div>
      </div>
    </div>

    <!-- Form panel -->
    <div class="form-panel">
      <div class="form-wrap">
        <h2 class="form-title">Welcome back</h2>
        <p class="form-sub">Log in to continue to your dashboard</p>

        <form class="form" autocomplete="on" @submit.prevent="submit">
          <label class="field-label" for="username">Username</label>
          <el-input
            id="username"
            v-model="form.username"
            size="large"
            autocomplete="username"
            placeholder="e.g. admin"
            :autofocus="true"
            @keyup.enter="submit"
          >
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>

          <label class="field-label" for="password">Password</label>
          <el-input
            id="password"
            v-model="form.password"
            type="password"
            size="large"
            autocomplete="current-password"
            show-password
            placeholder="123456 for every seed account"
            @keyup.enter="submit"
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>

          <transition name="fade">
            <el-alert
              v-if="errorMessage"
              :title="errorMessage"
              type="error"
              show-icon
              :closable="false"
              class="error"
            />
          </transition>

          <el-button
            type="primary"
            size="large"
            class="submit"
            :loading="loading"
            native-type="submit"
          >
            {{ loading ? 'Logging in…' : 'Log in' }}
          </el-button>
        </form>

        <div class="footer">
          10-Day Individual Project · Topic 6 · github.com/future59/School_project
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login {
  min-height: 100vh;
  display: flex;
}

/* ---------------------------------------------------------- brand panel */
.brand-panel {
  position: relative;
  flex: 1.1;
  overflow: hidden;
  background: linear-gradient(135deg, #0f172a 0%, #16233d 45%, #1e3a5f 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

/* slow drifting glow blobs */
.blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.55;
  animation: drift 14s ease-in-out infinite;
}

.blob-a {
  width: 340px;
  height: 340px;
  background: #2563eb;
  top: -80px;
  left: -60px;
}

.blob-b {
  width: 300px;
  height: 300px;
  background: #06b6d4;
  bottom: -70px;
  right: -50px;
  animation-delay: -5s;
}

.blob-c {
  width: 220px;
  height: 220px;
  background: #7c3aed;
  bottom: 20%;
  left: 30%;
  animation-delay: -9s;
}

@keyframes drift {
  0%, 100% { transform: translate(0, 0) scale(1); }
  33% { transform: translate(40px, -30px) scale(1.08); }
  66% { transform: translate(-30px, 25px) scale(0.95); }
}

.brand-content {
  position: relative;
  z-index: 1;
  width: min(480px, 86%);
  padding: 40px 0;
}

.brand-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 36px;
}

.brand-logo {
  font-size: 30px;
}

.brand-name {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.brand-title {
  font-size: 30px;
  line-height: 1.3;
  font-weight: 700;
  margin: 0 0 14px;
}

.brand-tagline {
  color: #b9c7dd;
  font-size: 14px;
  line-height: 1.6;
  margin: 0 0 26px;
}

.features {
  list-style: none;
  padding: 0;
  margin: 0 0 30px;
  display: grid;
  gap: 10px;
}

.features li {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #d7e2f2;
  font-size: 14px;
}

.f-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.08);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
}

.demo-box {
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 14px;
  padding: 14px 16px;
  backdrop-filter: blur(8px);
}

.demo-title {
  font-size: 12px;
  font-weight: 600;
  color: #c7d5ea;
  margin-bottom: 10px;
}

.demo-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.demo-chip {
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.16);
  color: #eef3fb;
  border-radius: 999px;
  padding: 5px 12px;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.15s ease, transform 0.15s ease;
  font-family: inherit;
}

.demo-chip:hover {
  background: rgba(59, 130, 246, 0.45);
  transform: translateY(-1px);
}

.demo-hint {
  margin-top: 10px;
  font-size: 11px;
  color: #8ba3c4;
}

/* ---------------------------------------------------------- form panel */
.form-panel {
  flex: 1;
  background: #f8fafc;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.form-wrap {
  width: min(380px, 100%);
  animation: rise 0.35s ease both;
}

@keyframes rise {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.form-title {
  font-size: 24px;
  margin: 0 0 4px;
}

.form-sub {
  color: #909399;
  font-size: 13.5px;
  margin: 0 0 26px;
}

.field-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #4a5568;
  margin: 0 0 6px;
}

.field-label + .el-input {
  margin-bottom: 18px;
}

.error {
  margin: 2px 0 16px;
}

.submit {
  width: 100%;
  margin-top: 6px;
  font-weight: 600;
  letter-spacing: 0.3px;
}

.footer {
  margin-top: 26px;
  text-align: center;
  color: #c0c4cc;
  font-size: 11.5px;
}

/* ---------------------------------------------------------- dark mode */
html.dark .brand-panel {
  background: linear-gradient(135deg, #05070d 0%, #0d1420 45%, #10233d 100%);
}

html.dark .form-panel {
  background: #141414;
}

html.dark .form-title {
  color: #e5eaf3;
}

html.dark .field-label {
  color: #a3a6ad;
}

/* ---------------------------------------------------------- responsive */
@media (max-width: 900px) {
  .brand-panel {
    display: none;
  }
}

/* ------------------------------------------------- reduce motion */
@media (prefers-reduced-motion: reduce) {
  .blob {
    animation: none;
  }

  .form-wrap {
    animation: none;
  }
}
</style>
