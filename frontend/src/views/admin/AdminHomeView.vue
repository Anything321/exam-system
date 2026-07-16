<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <section class="home-page">
    <div class="home-panel">
      <h1>管理端首页</h1>
    </div>
    <div class="quick-entry">
      <el-card shadow="never" class="entry-card">
        <h2>题库管理</h2>
        <el-button type="primary" @click="router.push('/admin/questions')">进入题库管理</el-button>
      </el-card>
      <el-card shadow="never" class="entry-card">
        <h2>考试管理</h2>
        <el-button type="primary" @click="router.push('/admin/exams')">进入考试管理</el-button>
      </el-card>
    </div>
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
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
}

.home-panel h1 {
  margin: 0;
  font-size: 28px;
}

.quick-entry {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.entry-card h2 {
  margin: 0 0 18px;
  font-size: 18px;
}

@media (max-width: 760px) {
  .quick-entry {
    grid-template-columns: 1fr;
  }
}
</style>
