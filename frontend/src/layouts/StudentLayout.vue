<script setup lang="ts">
import { Calendar, House, SwitchButton } from '@element-plus/icons-vue'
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
          <el-menu-item index="/student">
            <el-icon><House /></el-icon>
            <span>首页</span>
          </el-menu-item>
          <el-menu-item index="/student/exams">
            <el-icon><Calendar /></el-icon>
            <span>我的考试</span>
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
  min-height: 100vh;
  background: #f8fafc;
}

.topbar {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  border-bottom: 1px solid #d1fae5;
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
  min-height: calc(100vh - 64px);
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
}

.sidebar {
  border-right: 1px solid #d1fae5;
  background: #fff;
}

.sidebar :deep(.el-menu) {
  border-right: 0;
  padding: 16px 12px;
}

.content {
  padding: 28px;
}

@media (max-width: 900px) {
  .workspace {
    grid-template-columns: 1fr;
  }

  .sidebar {
    border-right: 0;
    border-bottom: 1px solid #d1fae5;
  }

  .sidebar :deep(.el-menu) {
    display: flex;
    gap: 8px;
    overflow-x: auto;
  }
}
</style>
