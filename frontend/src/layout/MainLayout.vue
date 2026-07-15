<template>
  <el-container class="layout-container">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="layout-aside">
      <div class="logo">
        <div class="logo-icon">
          <svg viewBox="0 0 32 32" fill="none" xmlns="http://www.w3.org/2000/svg">
            <rect width="32" height="32" rx="8" fill="url(#logoGrad)"/>
            <path d="M8 10h16v2H8zm0 5h12v2H8zm0 5h14v2H8z" fill="#fff"/>
            <defs><linearGradient id="logoGrad" x1="0" y1="0" x2="32" y2="32"><stop stop-color="#1890FF"/><stop offset="1" stop-color="#36CFC9"/></linearGradient></defs>
          </svg>
        </div>
        <transition name="fade">
          <span v-if="!isCollapse" class="logo-text">码上学</span>
        </transition>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        class="sidebar-menu"
      >
        <template v-for="route in menuRoutes" :key="route.path">
          <el-menu-item v-if="!route.children" :index="'/' + route.path">
            <el-icon><component :is="route.meta.icon" /></el-icon>
            <template #title>{{ route.meta.title }}</template>
          </el-menu-item>
          <el-sub-menu v-else :index="'/' + route.path">
            <template #title>
              <el-icon><component :is="route.meta.icon" /></el-icon>
              <span>{{ route.meta.title }}</span>
            </template>
            <el-menu-item v-for="child in route.children" :key="child.path" :index="'/' + child.path">
              <el-icon v-if="child.meta?.icon"><component :is="child.meta.icon" /></el-icon>
              <template #title>{{ child.meta.title }}</template>
            </el-menu-item>
          </el-sub-menu>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="layout-header">
        <div class="header-left">
          <el-button
            :icon="isCollapse ? Expand : Fold"
            text
            class="collapse-btn"
            @click="isCollapse = !isCollapse"
          />
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle && currentTitle !== '首页'">{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown trigger="click">
            <span class="user-info">
              <el-avatar :size="32" :src="userStore.userInfo?.avatar || defaultAvatar" class="user-avatar" />
              <span class="user-name">{{ userStore.userInfo?.realName || userStore.userInfo?.username || '用户' }}</span>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/profile')">
                  <el-icon><User /></el-icon> 个人中心
                </el-dropdown-item>
                <el-dropdown-item @click="$router.push('/enrollment')" v-if="userStore.isStudent()">
                  <el-icon><Collection /></el-icon> 我的课程
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ArrowDown, User, Collection, SwitchButton, Expand, Fold } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta?.title || '')

const menuRoutes = computed(() => {
  const userType = userStore.getUserType()
  return router.options.routes
    .find(r => r.path === '/')?.children
    ?.filter(r => {
      if (r.meta?.hidden) return false
      // 如果有 permCode，优先用权限控制；否则回退到角色控制
      if (r.meta?.permCode) {
        return userStore.hasPermission(r.meta.permCode)
      }
      return r.meta?.roles?.includes(userType)
    }) || []
})

// 页面刷新时，如果已登录则加载权限
onMounted(() => {
  if (userStore.token && userStore.permissions.length === 0) {
    userStore.loadPermissions()
  }
})

const handleLogout = () => {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout-container {
  height: 100vh;
  background: var(--color-bg-page);
}

/* ===== 侧边栏 - 白色极简风格 ===== */
.layout-aside {
  background: var(--color-bg-sidebar);
  border-right: 1px solid var(--color-border-light);
  overflow-y: auto;
  overflow-x: hidden;
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
}

/* Logo */
.logo {
  height: var(--header-height);
  display: flex;
  align-items: center;
  padding: 0 var(--spacing-lg);
  gap: var(--spacing-md);
  border-bottom: 1px solid var(--color-divider);
  flex-shrink: 0;
}

.logo-icon svg {
  width: 32px;
  height: 32px;
  flex-shrink: 0;
}

.logo-text {
  font-size: var(--font-size-lg);
  font-weight: var(--font-weight-bold);
  color: var(--color-primary);
  white-space: nowrap;
}

/* 菜单 */
.sidebar-menu {
  flex: 1;
  padding: var(--spacing-sm) var(--spacing-sm);
  background: transparent;
}

.sidebar-menu:not(.el-menu--collapse) {
  width: calc(var(--sidebar-width) - 1px);
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  height: 44px;
  line-height: 44px;
  margin: 2px 0;
  border-radius: var(--radius-md);
  color: var(--color-text-regular);
  font-weight: var(--font-weight-medium);
  font-size: var(--font-size-sm);
  transition: all var(--transition-fast);
}

:deep(.el-menu-item:hover),
:deep(.el-sub-menu__title:hover) {
  background: var(--color-bg-sidebar-hover);
  color: var(--color-text-primary);
}

:deep(.el-menu-item.is-active) {
  background: var(--color-bg-sidebar-active);
  color: var(--color-primary);
  font-weight: var(--font-weight-semibold);
}

:deep(.el-menu-item.is-active .el-icon) {
  color: var(--color-primary);
}

:deep(.el-sub-menu .el-menu-item) {
  padding-left: 48px !important;
  height: 40px;
  line-height: 40px;
  font-size: var(--font-size-xs);
}

:deep(.el-sub-menu .el-menu-item.is-active) {
  background: var(--color-bg-sidebar-active);
}

:deep(.el-menu--collapse .el-menu-item),
:deep(.el-menu--collapse .el-sub-menu__title) {
  margin: 2px 0;
  padding: 0 !important;
  display: flex;
  justify-content: center;
}

/* ===== Header ===== */
.layout-header {
  height: var(--header-height);
  background: var(--color-bg-card);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--spacing-xl);
  border-bottom: 1px solid var(--color-border-light);
  box-shadow: var(--shadow-sm);
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.collapse-btn {
  color: var(--color-text-secondary);
  font-size: 18px;
}

.collapse-btn:hover {
  color: var(--color-text-primary);
  background: var(--color-bg-sidebar-hover);
  border-radius: var(--radius-sm);
}

.header-right {
  display: flex;
  align-items: center;
}

.user-info {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  padding: var(--spacing-xs) var(--spacing-md);
  border-radius: var(--radius-full);
  transition: all var(--transition-fast);
}

.user-info:hover {
  background: var(--color-bg-sidebar-hover);
}

.user-avatar {
  border: 2px solid var(--color-primary-light);
}

.user-name {
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-medium);
  color: var(--color-text-primary);
}

.user-arrow {
  color: var(--color-text-secondary);
  font-size: 12px;
}

/* ===== Main Content ===== */
.layout-main {
  background: var(--color-bg-page);
  padding: var(--spacing-xl);
  min-height: calc(100vh - var(--header-height));
  overflow-y: auto;
}

/* ===== 过渡动画 ===== */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
