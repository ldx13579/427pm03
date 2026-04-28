<template>
  <div>
    <Header />
    
    <div class="page-container">
      <div class="filter-bar">
        <div class="filter-section">
          <span class="filter-label">类型：</span>
          <el-select
            v-model="filters.genre"
            placeholder="全部类型"
            clearable
            @change="handleFilterChange"
            style="width: 150px"
          >
            <el-option label="动作" value="动作" />
            <el-option label="喜剧" value="喜剧" />
            <el-option label="爱情" value="爱情" />
            <el-option label="科幻" value="科幻" />
            <el-option label="悬疑" value="悬疑" />
            <el-option label="恐怖" value="恐怖" />
            <el-option label="动画" value="动画" />
            <el-option label="纪录片" value="纪录片" />
          </el-select>
        </div>
        
        <div class="filter-section">
          <span class="filter-label">地区：</span>
          <el-select
            v-model="filters.region"
            placeholder="全部地区"
            clearable
            @change="handleFilterChange"
            style="width: 150px"
          >
            <el-option label="中国大陆" value="中国大陆" />
            <el-option label="中国香港" value="中国香港" />
            <el-option label="中国台湾" value="中国台湾" />
            <el-option label="美国" value="美国" />
            <el-option label="日本" value="日本" />
            <el-option label="韩国" value="韩国" />
            <el-option label="欧洲" value="欧洲" />
            <el-option label="印度" value="印度" />
          </el-select>
        </div>
        
        <div class="filter-section">
          <span class="filter-label">排序：</span>
          <el-select
            v-model="sortBy"
            placeholder="默认排序"
            @change="handleSortChange"
            style="width: 150px"
          >
            <el-option label="最新上映" value="releaseDate" />
            <el-option label="评分最高" value="rating" />
            <el-option label="评价最多" value="ratingCount" />
            <el-option label="最多浏览" value="viewCount" />
          </el-select>
        </div>
      </div>
      
      <div v-if="loading" class="loading-container">
        <el-icon class="is-loading" :size="40"><Loading /></el-icon>
      </div>
      
      <div v-else-if="movies.length === 0" class="empty-state">
        <el-icon :size="60" color="#c0c4cc"><Box /></el-icon>
        <p style="margin-top: 15px; font-size: 16px">暂无电影数据</p>
      </div>
      
      <div v-else class="movie-grid">
        <div
          v-for="movie in movies"
          :key="movie.id"
          class="movie-card card-hover"
          @click="goToDetail(movie.id)"
        >
          <el-card shadow="hover">
            <img
              :src="movie.poster || 'https://picsum.photos/300/420'"
              :alt="movie.title"
              class="movie-poster"
            />
            <div class="movie-info">
              <div class="movie-title">{{ movie.title }}</div>
              <div class="movie-rating">
                <el-icon><Star /></el-icon>
                {{ movie.avgRating || '暂无评分' }}
                <span v-if="movie.ratingCount">({{ movie.ratingCount }}人评价)</span>
              </div>
              <div class="movie-genre">{{ movie.genre || '暂无类型信息' }}</div>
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
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getMovieList } from '@/api/movie'
import Header from '@/components/Header.vue'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const movies = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(12)
const sortBy = ref('')

const filters = reactive({
  genre: '',
  region: ''
})

const fetchMovies = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    
    if (route.query.keyword) {
      params.keyword = route.query.keyword
    }
    if (filters.genre) {
      params.genre = filters.genre
    }
    if (filters.region) {
      params.region = filters.region
    }
    if (sortBy.value) {
      params.sortBy = sortBy.value
      params.sortOrder = 'desc'
    }
    
    const res = await getMovieList(params)
    if (res.code === 200) {
      movies.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取电影列表失败:', error)
  } finally {
    loading.value = false
  }
}

const goToDetail = (id) => {
  router.push(`/movies/${id}`)
}

const handleFilterChange = () => {
  pageNum.value = 1
  fetchMovies()
}

const handleSortChange = () => {
  pageNum.value = 1
  fetchMovies()
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchMovies()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

watch(
  () => route.query.keyword,
  () => {
    pageNum.value = 1
    fetchMovies()
  }
)

onMounted(() => {
  fetchMovies()
})
</script>

<style scoped>
.filter-bar {
  display: flex;
  gap: 20px;
  margin-bottom: 25px;
  padding: 20px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.filter-section {
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-label {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.movie-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 20px;
}
</style>
