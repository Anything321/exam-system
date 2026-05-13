<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <section class="home-page">
    <div class="home-panel">
      <h1>学生端首页</h1>
    </div>
    <el-card shadow="never" class="entry-card">
      <h2>我的考试</h2>
      <el-button type="primary" @click="router.push('/student/exams')">查看我的考试</el-button>
    </el-card>
  </section>
</template>

<style scoped>
.home-page {
  display: grid;
  gap: 18px;
}

.home-panel {
  min-height: 220px;
  display: flex;
  align-items: center;
  padding: 32px;
  border: 1px solid #d1fae5;
  border-radius: 8px;
  background: #fff;
}

.home-panel h1 {
  margin: 0;
  font-size: 28px;
}

.entry-card h2 {
  margin: 0 0 18px;
  font-size: 18px;
}
</style>
