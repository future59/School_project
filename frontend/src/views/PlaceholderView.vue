<script setup>
import { useRoute } from 'vue-router'

const route = useRoute()
</script>

<template>
  <div>
    <h2>{{ route.meta.title }}</h2>
    <el-empty :description="`This module is built in Stage ${route.meta.stage}.`" />
  </div>
</template>
