<template>
  <header class="header-container">
    <div class="header-content">
      <div class="logo" @click="goHome">
        <el-icon><Film /></el-icon>
        <span>电影评价</span>
      </div>
      
      <nav class="nav-menu">
        <router-link 
          to="/movies" 
          class="nav-item"
          :class="{ active: $route.path === '/movies' || $route.path === '/' }"
        >
          电影列表
        </router-link>
        <router-link 
          v-if="userStore.isLoggedIn" 
          to="/favorites" 
          class="nav-item"
          :class="{ active: $route.path === '/favorites' }"
        >
          我的收藏
        </router-link>
        <router-link 
          v-if="userStore.isAdmin" 
          to="/admin" 
          class="nav-item"
          :class="{ active: $route.path.startsWith('/admin') }"
        >
          管理后台
        </router-link>
      </nav>
      
      <div class="user-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索电影..."
          class="search-box"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        
        <template v-if="userStore.isLoggedIn">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32">
                <el-icon v-if="!userStore.userInfo.avatar"><UserFilled /></el-icon>
                <img v-else :src="userStore.userInfo.avatar" />
              </el-avatar>
              <span class="username">{{ userStore.userInfo.nickname || userStore.userInfo.username }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item command="favorites">
                  <el-icon><Star /></el-icon>
                  我的收藏
                </el-dropdown-item>
                <el-dropdown-item v-if="userStore.isAdmin" command="admin">
                  <el-icon><Setting /></el-icon>
                  管理后台
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        
        <template v-else>
          <el-button type="primary" @click="router.push('/login')">
            登录
          </el-button>
          <el-button @click="router.push('/register')">
            注册
          </el-button>
        </template>
      </div>
    </div>
  </header>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const searchKeyword = ref('')

const goHome = () => {
  router.push('/movies')
}

const handleSearch = () => {
  if (route.path !== '/movies') {
    router.push({
      path: '/movies',
      query: { keyword: searchKeyword.value || undefined }
    })
  } else {
    router.replace({
      path: '/movies',
      query: { ...route.query, keyword: searchKeyword.value || undefined, pageNum: 1 }
    })
  }
}

const handleCommand = (command) => {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'favorites':
      router.push('/favorites')
      break
    case 'admin':
      router.push('/admin')
      break
    case 'logout':
      ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        userStore.logout()
        ElMessage.success('已退出登录')
        router.push('/movies')
      }).catch(() => {})
      break
  }
}
</script>

<style scoped>
.user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  
  .username {
    margin-left: 8px;
    color: #e5e7eb;
    font-size: 14px;
  }
}
</style>
