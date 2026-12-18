<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const errorMessage = ref('')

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
    router.push('/')
  } catch (error) {
    errorMessage.value = error.message || 'Login failed'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <el-card class="login-card" shadow="always">
      <div class="logo">🎓</div>
      <h2 class="title">Student Comprehensive Evaluation</h2>
      <p class="subtitle">Conduct Credit Management System</p>
      <el-form :model="form" label-position="top" @submit.prevent="submit">
        <el-form-item label="Username">
          <el-input
            v-model="form.username"
            size="large"
            placeholder="e.g. admin"
            autofocus
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-form-item label="Password">
          <el-input
            v-model="form.password"
            type="password"
            size="large"
            show-password
            placeholder="123456 for every seed account"
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-alert
          v-if="errorMessage"
          :title="errorMessage"
          type="error"
          show-icon
          :closable="false"
          class="error"
        />
        <el-button type="primary" size="large" class="submit" :loading="loading" native-type="submit">
          Log in
        </el-button>
      </el-form>
      <div class="footer">10-Day Individual Project · Topic 6</div>
    </el-card>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f2d3d 0%, #2d4a6b 60%, #409eff 140%);
  padding: 16px;
}

.login-card {
  width: 400px;
  border-radius: 14px;
  padding: 8px 12px 4px;
}

.logo {
  font-size: 44px;
  text-align: center;
  margin-top: 8px;
}

.title {
  text-align: center;
  font-size: 19px;
  margin: 8px 0 2px;
  color: #1f2d3d;
}

.subtitle {
  text-align: center;
  color: #909399;
  font-size: 13px;
  margin: 0 0 22px;
}

.error {
  margin-bottom: 16px;
}

.submit {
  width: 100%;
  margin-top: 4px;
}

.footer {
  text-align: center;
  color: #c0c4cc;
  font-size: 12px;
  margin-top: 20px;
}
</style>
