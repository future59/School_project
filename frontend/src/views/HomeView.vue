<script setup>
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
</script>

<template>
  <div>
    <h2>Welcome, {{ auth.user?.realName }}</h2>
    <p>
      You are logged in as <el-tag>{{ auth.user?.role }}</el-tag>.
      Use the menu on the left — modules are built stage by stage.
    </p>
    <el-empty description="Dashboard content arrives in later stages" />
  </div>
</template>
