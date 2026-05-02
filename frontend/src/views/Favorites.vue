<template>
  <div>
    <Header />
    
    <div class="page-container">
      <div class="favorites-container">
        <div class="page-header">
          <h2>我的收藏</h2>
        </div>
        
        <div v-if="loading" class="loading-container">
          <el-icon class="is-loading" :size="40"><Loading /></el-icon>
        </div>
        
        <div v-else-if="favorites.length === 0" class="empty-state">
          <el-icon :size="60" color="#c0c4cc"><Star /></el-icon>
          <p style="margin-top: 15px; font-size: 16px">暂无收藏的电影</p>
          <el-button type="primary" style="margin-top: 20px" @click="router.push('/movies')">
            去看看电影
          </el-button>
        </div>
        
        <div v-else class="favorites-grid">
          <div
            v-for="item in favorites"
            :key="item.favoriteId"
            class="favorite-item"
          >
            <el-card shadow="hover">
              <div class="movie-card card-hover" @click="goToDetail(item.movieId)">
                <img
                  :src="item.poster || 'https://picsum.photos/300/420'"
                  :alt="item.title"
                  class="movie-poster"
                />
                <div class="movie-info">
                  <div class="movie-title">{{ item.title }}</div>
                  <div class="movie-rating">
                    <el-icon><Star /></el-icon>
                    {{ item.avgRating || '暂无评分' }}
                  </div>
                  <div class="movie-genre">{{ item.genre || '暂无类型' }}</div>
                </div>
              </div>
              
              <div class="favorite-actions">
                <span class="favorite-time">
                  收藏于 {{ formatTime(item.favoriteTime) }}
                </span>
                <el-button
                  type="danger"
                  size="small"
                  text
                  @click.stop="handleRemoveFavorite(item)"
                >
                  <el-icon><Delete /></el-icon>
                  取消收藏
                </el-button>
              </div>
            </el-card>
          </div>
        </div>
        
        <el-pagination
          v-if="total > 0"
          class="pagination-center"
          background
          layout="prev, pager, next, jumper, total"
          :page-size="pageSize"
          :current-page="pageNum"
          :total="total"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyFavorites, toggleFavorite } from '@/api/user'
import Header from '@/components/Header.vue'

const router = useRouter()

const loading = ref(false)
const favorites = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(12)

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleDateString('zh-CN')
}

const fetchFavorites = async () => {
  loading.value = true
  try {
    const res = await getMyFavorites({
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    if (res.code === 200) {
      favorites.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取收藏列表失败:', error)
  } finally {
    loading.value = false
  }
}

const goToDetail = (id) => {
  router.push(`/movies/${id}`)
}

const handleRemoveFavorite = async (item) => {
  try {
    await ElMessageBox.confirm('确定要取消收藏该电影吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    const res = await toggleFavorite(item.movieId)
    if (res.code === 200) {
      ElMessage.success('已取消收藏')
      fetchFavorites()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('取消收藏失败:', error)
    }
  }
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchFavorites()
}

onMounted(() => {
  fetchFavorites()
})
</script>

<style scoped>
.favorites-container {
  background: #fff;
  border-radius: 8px;
  padding: 30px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.page-header {
  margin-bottom: 25px;
  
  h2 {
    font-size: 20px;
    font-weight: 600;
    color: #333;
    margin: 0;
  }
}

.favorites-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 20px;
}

.favorite-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #e4e7ed;
}

.favorite-time {
  font-size: 12px;
  color: #909399;
}
</style>
