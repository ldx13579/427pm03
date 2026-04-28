<template>
  <div class="favorites">
    <el-card>
      <template #header>
        <h2>我的收藏</h2>
      </template>
      
      <div v-if="favorites.length === 0">
        <el-empty description="暂无收藏的电影">
          <el-button type="primary" @click="goToMovies">去逛逛</el-button>
        </el-empty>
      </div>
      
      <el-row :gutter="20" v-else>
        <el-col :span="6" v-for="favorite in favorites" :key="favorite.id">
          <el-card class="movie-card" shadow="hover">
            <template #header>
              <div class="movie-poster" @click="goToMovie(favorite.movie.id)">
                <img :src="favorite.movie.poster || defaultPoster" :alt="favorite.movie.title" />
              </div>
            </template>
            <div class="movie-info">
              <h3 class="movie-title" @click="goToMovie(favorite.movie.id)">{{ favorite.movie.title }}</h3>
              <p class="movie-rating">
                <el-rate v-model="favorite.movie.averageRating" disabled :max="10" />
              </p>
              <p class="movie-genre">{{ favorite.movie.genre || '未知类型' }}</p>
              <div class="movie-actions">
                <el-button type="danger" size="small" @click="removeFavorite(favorite)">
                  取消收藏
                </el-button>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const router = useRouter()

const favorites = ref([])
const defaultPoster = 'https://picsum.photos/300/450'

const fetchFavorites = async () => {
  try {
    const data = await api.get('/favorites')
    favorites.value = data
  } catch (error) {
    console.error('获取收藏失败:', error)
  }
}

const goToMovie = (id) => {
  router.push(`/movies/${id}`)
}

const goToMovies = () => {
  router.push('/movies')
}

const removeFavorite = async (favorite) => {
  try {
    await ElMessageBox.confirm('确定要取消收藏这部电影吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await api.delete(`/favorites/movie/${favorite.movie.id}`)
    ElMessage.success('已取消收藏')
    fetchFavorites()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败')
    }
  }
}

onMounted(() => {
  fetchFavorites()
})
</script>

<style scoped>
.favorites {
  padding: 20px 0;
}

.movie-card {
  cursor: pointer;
  margin-bottom: 20px;
}

.movie-poster {
  height: 250px;
  overflow: hidden;
}

.movie-poster img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.movie-info h3 {
  font-size: 16px;
  margin: 0 0 10px 0;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.movie-rating {
  margin: 0 0 5px 0;
}

.movie-genre {
  font-size: 12px;
  color: #909399;
  margin: 0 0 10px 0;
}

.movie-actions {
  display: flex;
  justify-content: center;
}
</style>
