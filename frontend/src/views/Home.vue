<template>
  <div class="home">
    <el-carousel :interval="4000" height="300px" class="banner">
      <el-carousel-item v-for="movie in bannerMovies" :key="movie.id">
        <div class="banner-item" :style="{ background: getBannerBackground(movie) }">
          <div class="banner-content">
            <h2>{{ movie.title }}</h2>
            <p>{{ movie.description?.substring(0, 100) }}...</p>
            <el-button type="primary" @click="goToMovie(movie.id)">查看详情</el-button>
          </div>
        </div>
      </el-carousel-item>
    </el-carousel>

    <div class="section">
      <div class="section-header">
        <h2>热门电影</h2>
        <el-button text @click="goToMovies">查看更多</el-button>
      </div>
      <el-row :gutter="20">
        <el-col :span="6" v-for="movie in topRatedMovies" :key="movie.id">
          <el-card class="movie-card" shadow="hover" @click="goToMovie(movie.id)">
            <template #header>
              <div class="movie-poster">
                <img :src="movie.poster || defaultPoster" :alt="movie.title" />
                <div class="movie-rating">
                  <el-rate v-model="movie.averageRating" disabled :max="10" show-score text-color="#ff9900" />
                </div>
              </div>
            </template>
            <div class="movie-info">
              <h3 class="movie-title">{{ movie.title }}</h3>
              <p class="movie-genre">{{ movie.genre }}</p>
              <p class="movie-date">{{ movie.releaseDate }}</p>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <div class="section">
      <div class="section-header">
        <h2>最多浏览</h2>
        <el-button text @click="goToMovies">查看更多</el-button>
      </div>
      <el-row :gutter="20">
        <el-col :span="6" v-for="movie in mostViewedMovies" :key="movie.id">
          <el-card class="movie-card" shadow="hover" @click="goToMovie(movie.id)">
            <template #header>
              <div class="movie-poster">
                <img :src="movie.poster || defaultPoster" :alt="movie.title" />
                <div class="movie-rating">
                  <el-rate v-model="movie.averageRating" disabled :max="10" show-score text-color="#ff9900" />
                </div>
              </div>
            </template>
            <div class="movie-info">
              <h3 class="movie-title">{{ movie.title }}</h3>
              <p class="movie-genre">{{ movie.genre }}</p>
              <p class="movie-views">{{ movie.viewCount }} 人看过</p>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'

const router = useRouter()

const bannerMovies = ref([])
const topRatedMovies = ref([])
const mostViewedMovies = ref([])

const defaultPoster = 'https://picsum.photos/300/450'

const getBannerBackground = (movie) => {
  return `linear-gradient(rgba(0,0,0,0.3), rgba(0,0,0,0.7)), url(${movie.poster || 'https://picsum.photos/1200/400'}) center/cover`
}

const goToMovie = (id) => {
  router.push(`/movies/${id}`)
}

const goToMovies = () => {
  router.push('/movies')
}

const fetchTopRated = async () => {
  try {
    const data = await api.get('/movies/top-rated')
    topRatedMovies.value = data
    bannerMovies.value = data.slice(0, 3)
  } catch (error) {
    console.error('获取热门电影失败:', error)
  }
}

const fetchMostViewed = async () => {
  try {
    const data = await api.get('/movies/most-viewed')
    mostViewedMovies.value = data
  } catch (error) {
    console.error('获取最多浏览电影失败:', error)
  }
}

onMounted(() => {
  fetchTopRated()
  fetchMostViewed()
})
</script>

<style scoped>
.home {
  padding: 0;
}

.banner {
  margin-bottom: 30px;
}

.banner-item {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 300px;
  background-size: cover;
  background-position: center;
}

.banner-content {
  text-align: center;
  color: white;
  max-width: 600px;
}

.banner-content h2 {
  font-size: 36px;
  margin-bottom: 20px;
  text-shadow: 2px 2px 4px rgba(0,0,0,0.5);
}

.banner-content p {
  font-size: 16px;
  margin-bottom: 20px;
  text-shadow: 1px 1px 2px rgba(0,0,0,0.5);
}

.section {
  margin-bottom: 40px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.section-header h2 {
  font-size: 24px;
  color: #303133;
}

.movie-card {
  cursor: pointer;
  margin-bottom: 20px;
}

.movie-poster {
  position: relative;
  height: 300px;
  overflow: hidden;
}

.movie-poster img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.movie-rating {
  position: absolute;
  bottom: 10px;
  right: 10px;
  background: rgba(0,0,0,0.7);
  padding: 5px 10px;
  border-radius: 4px;
}

.movie-info h3 {
  font-size: 16px;
  margin: 0 0 5px 0;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.movie-genre {
  font-size: 12px;
  color: #909399;
  margin: 0 0 5px 0;
}

.movie-date, .movie-views {
  font-size: 12px;
  color: #c0c4cc;
  margin: 0;
}
</style>
