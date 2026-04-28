<template>
  <div class="movie-manage-container">
    <div class="page-header">
      <h2>电影管理</h2>
      <el-button type="primary" @click="handleAddMovie">
        <el-icon><Plus /></el-icon>
        添加电影
      </el-button>
    </div>
    
    <div class="filter-bar">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索电影标题/导演..."
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
        style="width: 300px"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      
      <el-select
        v-model="statusFilter"
        placeholder="全部状态"
        clearable
        @change="handleSearch"
        style="width: 150px"
      >
        <el-option label="已上架" :value="1" />
        <el-option label="已下架" :value="0" />
      </el-select>
      
      <el-button type="primary" @click="handleSearch">
        搜索
      </el-button>
    </div>
    
    <el-table
      v-loading="loading"
      :data="movies"
      style="width: 100%"
      stripe
    >
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column label="海报" width="120">
        <template #default="{ row }">
          <el-image
            :src="row.poster || 'https://picsum.photos/60/80'"
            :preview-src-list="[row.poster]"
            fit="cover"
            style="width: 60px; height: 80px; border-radius: 4px"
          />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="电影标题" min-width="150" />
      <el-table-column prop="genre" label="类型" width="120" show-overflow-tooltip />
      <el-table-column prop="region" label="地区" width="100" />
      <el-table-column label="评分" width="100">
        <template #default="{ row }">
          <span :class="{ 'no-rating': !row.avgRating }">
            {{ row.avgRating || '暂无' }}
          </span>
          <span v-if="row.ratingCount" class="rating-count">
            ({{ row.ratingCount }})
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="releaseDate" label="上映日期" width="120" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '已上架' : '已下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" size="small" text @click="handleEditMovie(row)">
            编辑
          </el-button>
          <el-button
            :type="row.status === 1 ? 'warning' : 'success'"
            size="small"
            text
            @click="handleToggleStatus(row)"
          >
            {{ row.status === 1 ? '下架' : '上架' }}
          </el-button>
          <el-button type="danger" size="small" text @click="handleDeleteMovie(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <el-pagination
      class="pagination-center"
      background
      layout="total, sizes, prev, pager, next, jumper"
      :page-sizes="[10, 20, 50, 100]"
      :page-size="pageSize"
      :current-page="pageNum"
      :total="total"
      @size-change="handleSizeChange"
      @current-change="handlePageChange"
      style="margin-top: 20px"
    />
    
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑电影' : '添加电影'"
      width="700px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="movieFormRef"
        :model="movieForm"
        :rules="rules"
        label-width="100px"
        :inline="false"
      >
        <el-form-item label="海报">
          <el-upload
            class="avatar-uploader"
            :action="uploadAction"
            :headers="uploadHeaders"
            :show-file-list="false"
            :on-success="handlePosterSuccess"
            :before-upload="beforePosterUpload"
          >
            <img v-if="movieForm.poster" :src="movieForm.poster" class="poster-preview" />
            <div v-else class="upload-placeholder">
              <el-icon :size="30"><Plus /></el-icon>
              <span style="margin-top: 8px; font-size: 12px; color: #909399">上传海报</span>
            </div>
          </el-upload>
        </el-form-item>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="电影标题" prop="title">
              <el-input v-model="movieForm.title" placeholder="请输入电影标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="导演">
              <el-input v-model="movieForm.director" placeholder="请输入导演" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="类型">
              <el-input v-model="movieForm.genre" placeholder="如：动作,喜剧,爱情" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="地区">
              <el-input v-model="movieForm.region" placeholder="如：中国大陆,美国" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="时长(分钟)">
              <el-input-number
                v-model="movieForm.duration"
                :min="1"
                :max="1000"
                placeholder="请输入时长"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上映日期">
              <el-date-picker
                v-model="movieForm.releaseDate"
                type="date"
                placeholder="选择上映日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="主演">
          <el-input v-model="movieForm.actors" placeholder="请输入主演，用逗号分隔" />
        </el-form-item>
        
        <el-form-item label="简介">
          <el-input
            v-model="movieForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入电影简介"
          />
        </el-form-item>
        
        <el-form-item label="状态">
          <el-radio-group v-model="movieForm.status">
            <el-radio :value="1">上架</el-radio>
            <el-radio :value="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitMovie" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminMovieList, addMovie, updateMovie, deleteMovie, updateMovieStatus } from '@/api/movie'

const loading = ref(false)
const movies = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const searchKeyword = ref('')
const statusFilter = ref(null)

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const movieFormRef = ref(null)

const movieForm = reactive({
  id: null,
  title: '',
  poster: '',
  description: '',
  director: '',
  actors: '',
  genre: '',
  region: '',
  duration: null,
  releaseDate: '',
  status: 1
})

const rules = {
  title: [
    { required: true, message: '请输入电影标题', trigger: 'blur' }
  ]
}

const uploadAction = computed(() => '/api/files/upload')
const uploadHeaders = computed(() => ({
  'Authorization': `Bearer ${localStorage.getItem('token')}`
}))

const fetchMovies = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    
    if (searchKeyword.value) {
      params.keyword = searchKeyword.value
    }
    if (statusFilter.value !== null) {
      params.status = statusFilter.value
    }
    
    const res = await getAdminMovieList(params)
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

const handleSearch = () => {
  pageNum.value = 1
  fetchMovies()
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchMovies()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  pageNum.value = 1
  fetchMovies()
}

const resetForm = () => {
  movieForm.id = null
  movieForm.title = ''
  movieForm.poster = ''
  movieForm.description = ''
  movieForm.director = ''
  movieForm.actors = ''
  movieForm.genre = ''
  movieForm.region = ''
  movieForm.duration = null
  movieForm.releaseDate = ''
  movieForm.status = 1
}

const handleAddMovie = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEditMovie = (row) => {
  isEdit.value = true
  movieForm.id = row.id
  movieForm.title = row.title
  movieForm.poster = row.poster
  movieForm.description = row.description
  movieForm.director = row.director
  movieForm.actors = row.actors
  movieForm.genre = row.genre
  movieForm.region = row.region
  movieForm.duration = row.duration
  movieForm.releaseDate = row.releaseDate
  movieForm.status = row.status
  dialogVisible.value = true
}

const handleSubmitMovie = async () => {
  const valid = await movieFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  submitting.value = true
  try {
    const data = { ...movieForm }
    if (!data.duration) {
      delete data.duration
    }
    
    let res
    if (isEdit.value) {
      res = await updateMovie(data)
    } else {
      res = await addMovie(data)
    }
    
    if (res.code === 200) {
      ElMessage.success(isEdit.value ? '编辑成功' : '添加成功')
      dialogVisible.value = false
      fetchMovies()
    }
  } catch (error) {
    console.error('提交失败:', error)
  } finally {
    submitting.value = false
  }
}

const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '上架' : '下架'
  
  try {
    await ElMessageBox.confirm(`确定要${action}该电影吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    const res = await updateMovieStatus(row.id, newStatus)
    if (res.code === 200) {
      ElMessage.success(`${action}成功`)
      fetchMovies()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error(`${action}失败:`, error)
    }
  }
}

const handleDeleteMovie = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该电影吗？此操作不可恢复！', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'error'
    })
    
    const res = await deleteMovie(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      fetchMovies()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
    }
  }
}

const handlePosterSuccess = (response) => {
  if (response.code === 200) {
    movieForm.poster = response.data.url
  }
}

const beforePosterUpload = (file) => {
  const isImage = file.type === 'image/jpeg' || file.type === 'image/png' || file.type === 'image/jpg'
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('上传图片只能是 JPG/PNG 格式!')
  }
  if (!isLt5M) {
    ElMessage.error('上传图片大小不能超过 5MB!')
  }
  return isImage && isLt5M
}

onMounted(() => {
  fetchMovies()
})
</script>

<style scoped>
.movie-manage-container {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  
  h2 {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin: 0;
  }
}

.filter-bar {
  display: flex;
  gap: 15px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.no-rating {
  color: #909399;
}

.rating-count {
  color: #909399;
  font-size: 12px;
}

.avatar-uploader {
  :deep(.el-upload) {
    border: 1px dashed var(--el-border-color);
    border-radius: 6px;
    cursor: pointer;
    position: relative;
    overflow: hidden;
    width: 120px;
    height: 160px;
    
    &:hover {
      border-color: var(--el-color-primary);
    }
  }
}

.poster-preview {
  width: 120px;
  height: 160px;
  object-fit: cover;
  border-radius: 4px;
}

.upload-placeholder {
  width: 120px;
  height: 160px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}
</style>
