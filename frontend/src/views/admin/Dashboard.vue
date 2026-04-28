<template>
  <div class="admin-dashboard">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #409eff">
              <el-icon size="32"><Film /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.movieCount }}</div>
              <div class="stat-label">电影总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #67c23a">
              <el-icon size="32"><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.userCount }}</div>
              <div class="stat-label">用户总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #e6a23c">
              <el-icon size="32"><ChatDotRound /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.reviewCount }}</div>
              <div class="stat-label">评论总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #f56c6c">
              <el-icon size="32"><View /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalViews }}</div>
              <div class="stat-label">总浏览量</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>快速操作</h3>
          </template>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-button type="primary" size="large" style="width: 100%; height: 80px" @click="goToMovieManagement">
                <div>
                  <el-icon size="24"><Plus /></el-icon>
                </div>
                <div>添加电影</div>
              </el-button>
            </el-col>
            <el-col :span="12">
              <el-button type="success" size="large" style="width: 100%; height: 80px" @click="goToStats">
                <div>
                  <el-icon size="24"><DataAnalysis /></el-icon>
                </div>
                <div>数据统计</div>
              </el-button>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>热门电影 TOP 5</h3>
          </template>
          <div class="movie-list">
            <div class="movie-item" v-for="(movie, index) in topMovies" :key="movie.id">
              <div class="movie-rank" :class="'rank-' + (index + 1)">
                {{ index + 1 }}
              </div>
              <div class="movie-poster">
                <img :src="movie.poster || defaultPoster" :alt="movie.title" />
              </div>
              <div class="movie-info">
                <h4 class="movie-title">{{ movie.title }}</h4>
                <div class="movie-stats">
                  <el-rate v-model="movie.averageRating" disabled :max="10" size="small" />
                  <span class="view-count">{{ movie.viewCount }} 人看过</span>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Film, User, ChatDotRound, View, Plus, DataAnalysis } from '@element-plus/icons-vue'
import api from '../../api'

const router = useRouter()

const defaultPoster = 'https://picsum.photos/60/90'

const stats = ref({
  movieCount: 0,
  userCount: 0,
  reviewCount: 0,
  totalViews: 0
})

const topMovies = ref([])

const goToMovieManagement = () => {
  router.push('/admin/movies')
}

const goToStats = () => {
  router.push('/admin/stats')
}

const fetchStats = async () => {
  try {
    const movies = await api.get('/movies', { params: { size: 1000 } })
    stats.value.movieCount = movies.totalElements || 0
    
    if (movies.content) {
      stats.value.totalViews = movies.content.reduce((sum, m) => sum + (m.viewCount || 0), 0)
      stats.value.reviewCount = movies.content.reduce((sum, m) => sum + (m.ratingCount || 0), 0)
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

const fetchTopMovies = async () => {
  try {
    const data = await api.get('/movies/most-viewed')
    topMovies.value = data.slice(0, 5)
  } catch (error) {
    console.error('获取热门电影失败:', error)
  }
}

onMounted(() => {
  fetchStats()
  fetchTopMovies()
})
</script>

<style scoped>
.admin-dashboard {
  padding: 20px 0;
}

.stat-card {
  margin-bottom: 20px;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 15px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.movie-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.movie-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.movie-rank {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  color: white;
  font-size: 14px;
}

.rank-1 { background: #ff6b6b; }
.rank-2 { background: #feca57; }
.rank-3 { background: #48dbfb; }
.rank-4, .rank-5 { background: #909399; }

.movie-poster {
  width: 50px;
  height: 75px;
  overflow: hidden;
  border-radius: 4px;
}

.movie-poster img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.movie-info {
  flex: 1;
}

.movie-title {
  font-size: 14px;
  margin: 0 0 5px 0;
  color: #303133;
}

.movie-stats {
  display: flex;
  align-items: center;
  gap: 10px;
}

.view-count {
  font-size: 12px;
  color: #909399;
}
</style>
