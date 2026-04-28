<template>
  <div class="movie-list">
    <div class="filter-section">
      <el-form :inline="true" :model="filterForm" class="filter-form">
        <el-form-item label="类型">
          <el-select v-model="filterForm.genre" placeholder="全部类型" clearable @change="handleFilter">
            <el-option label="动作" value="动作" />
            <el-option label="喜剧" value="喜剧" />
            <el-option label="爱情" value="爱情" />
            <el-option label="科幻" value="科幻" />
            <el-option label="悬疑" value="悬疑" />
            <el-option label="动画" value="动画" />
          </el-select>
        </el-form-item>
        <el-form-item label="地区">
          <el-select v-model="filterForm.region" placeholder="全部地区" clearable @change="handleFilter">
            <el-option label="中国大陆" value="中国大陆" />
            <el-option label="中国香港" value="中国香港" />
            <el-option label="中国台湾" value="中国台湾" />
            <el-option label="美国" value="美国" />
            <el-option label="日本" value="日本" />
            <el-option label="韩国" value="韩国" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-select v-model="filterForm.sortBy" @change="handleFilter">
            <el-option label="最新上映" value="releaseDate" />
            <el-option label="评分最高" value="averageRating" />
            <el-option label="热度最高" value="viewCount" />
            <el-option label="创建时间" value="createdAt" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleFilter">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="movie-grid">
      <el-row :gutter="20">
        <el-col :span="6" v-for="movie in movies" :key="movie.id">
          <el-card class="movie-card" shadow="hover" @click="goToMovie(movie.id)">
            <template #header>
              <div class="movie-poster">
                <img :src="movie.poster || defaultPoster" :alt="movie.title" />
                <div class="movie-rating" v-if="movie.averageRating > 0">
                  <el-rate v-model="movie.averageRating" disabled :max="10" show-score text-color="#ff9900" />
                </div>
                <div class="movie-status" v-if="!movie.isActive">
                  <el-tag type="danger">已下架</el-tag>
                </div>
              </div>
            </template>
            <div class="movie-info">
              <h3 class="movie-title">{{ movie.title }}</h3>
              <p class="movie-genre">{{ movie.genre || '未知类型' }} | {{ movie.region || '未知地区' }}</p>
              <p class="movie-meta">
                <span v-if="movie.releaseDate">{{ movie.releaseDate }}</span>
                <span v-if="movie.duration"> | {{ movie.duration }}分钟</span>
              </p>
              <p class="movie-stats">
                <span>评分: {{ movie.averageRating || '暂无' }}</span>
                <span>{{ movie.ratingCount }}人评价</span>
                <span>{{ movie.viewCount }}人看过</span>
              </p>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <div class="pagination-container" v-if="total > 0">
      <el-pagination
        v-model:current-page="filterForm.page"
        v-model:page-size="filterForm.size"
        :page-sizes="[12, 24, 48]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>

    <el-empty v-if="movies.length === 0 && !loading" description="暂无电影" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'

const router = useRouter()

const movies = ref([])
const total = ref(0)
const loading = ref(false)

const defaultPoster = 'https://picsum.photos/300/450'

const filterForm = reactive({
  page: 1,
  size: 12,
  sortBy: 'createdAt',
  sortDir: 'desc',
  genre: null,
  region: null
})

const fetchMovies = async () => {
  loading.value = true
  try {
    const params = {
      page: filterForm.page - 1,
      size: filterForm.size,
      sortBy: filterForm.sortBy,
      sortDir: filterForm.sortDir
    }
    
    if (filterForm.genre) params.genre = filterForm.genre
    if (filterForm.region) params.region = filterForm.region

    const data = await api.get('/movies', { params })
    movies.value = data.content
    total.value = data.totalElements
  } catch (error) {
    console.error('获取电影列表失败:', error)
  } finally {
    loading.value = false
  }
}

const goToMovie = (id) => {
  router.push(`/movies/${id}`)
}

const handleFilter = () => {
  filterForm.page = 1
  fetchMovies()
}

const resetFilter = () => {
  filterForm.page = 1
  filterForm.genre = null
  filterForm.region = null
  filterForm.sortBy = 'createdAt'
  filterForm.sortDir = 'desc'
  fetchMovies()
}

const handleSizeChange = (val) => {
  filterForm.size = val
  fetchMovies()
}

const handleCurrentChange = (val) => {
  filterForm.page = val
  fetchMovies()
}

onMounted(() => {
  fetchMovies()
})
</script>

<style scoped>
.movie-list {
  padding: 20px 0;
}

.filter-section {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  margin-bottom: 20px;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.movie-grid {
  margin-bottom: 20px;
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

.movie-status {
  position: absolute;
  top: 10px;
  right: 10px;
}

.movie-info h3 {
  font-size: 16px;
  margin: 0 0 8px 0;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.movie-genre {
  font-size: 13px;
  color: #606266;
  margin: 0 0 5px 0;
}

.movie-meta {
  font-size: 12px;
  color: #909399;
  margin: 0 0 5px 0;
}

.movie-stats {
  font-size: 12px;
  color: #909399;
  margin: 0;
  display: flex;
  justify-content: space-between;
}

.pagination-container {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}
</style>
