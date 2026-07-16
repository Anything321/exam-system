<script setup lang="ts">
import { Calendar, House, Notebook, SwitchButton, User } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'

import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

async function handleLogout() {
  userStore.logout()
  await router.replace('/login')
}
</script>

<template>
  <div class="shell">
    <header class="topbar">
      <div class="brand">在线考试系统</div>
      <div class="account">
        <span>{{ userStore.realName || userStore.username }}</span>
        <el-button :icon="SwitchButton" circle title="退出登录" @click="handleLogout" />
      </div>
    </header>
    <div class="workspace">
      <aside class="sidebar">
        <el-menu :default-active="route.path" router>
          <el-menu-item index="/admin">
            <el-icon><House /></el-icon>
            <span>首页</span>
          </el-menu-item>
          <el-menu-item index="/admin/questions">
            <el-icon><Notebook /></el-icon>
            <span>题库管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/exams">
            <el-icon><Calendar /></el-icon>
            <span>考试管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/students">
            <el-icon><User /></el-icon>
            <span>学生管理</span>
          </el-menu-item>
        </el-menu>
      </aside>
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.shell {
  width: 100%;
  max-width: 100%;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  overflow-x: hidden;
  background: #f8fafc;
}

.topbar {
  width: 100%;
  min-width: 0;
  height: 64px;
  flex: 0 0 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  border-bottom: 1px solid #e2e8f0;
  background: #fff;
}

.brand {
  font-size: 20px;
  font-weight: 700;
}

.account {
  display: flex;
  align-items: center;
  gap: 16px;
  color: #334155;
}

.workspace {
  width: 100%;
  min-width: 0;
  flex: 1;
  min-height: calc(100vh - 64px);
  display: flex;
  overflow: hidden;
}

.sidebar {
  width: 220px;
  min-width: 220px;
  flex: 0 0 220px;
  border-right: 1px solid #e2e8f0;
  overflow: hidden;
  background: #fff;
}

.sidebar :deep(.el-menu) {
  border-right: 0;
  padding: 16px 12px;
}

.content {
  width: 100%;
  max-width: 100%;
  min-width: 0;
  flex: 1;
  overflow-x: hidden;
  padding: 28px;
}

@media (max-width: 900px) {
  .workspace {
    flex-direction: column;
    overflow: visible;
  }

  .sidebar {
    width: 100%;
    min-width: 0;
    flex: 0 0 auto;
    border-right: 0;
    border-bottom: 1px solid #e2e8f0;
  }

  .sidebar :deep(.el-menu) {
    display: flex;
    gap: 8px;
    overflow-x: auto;
  }
}
</style>
