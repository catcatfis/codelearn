<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon :size="24"><Collection /></el-icon>
      <span>课程管理</span>
    </div>

    <div class="section-card animate-fade-in">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">课程列表</span>
        </div>
        <div class="header-actions">
          <el-button v-if="userStore.hasPermission('course:add')" type="primary" @click="$router.push('/course-edit')">
            <el-icon><Plus /></el-icon> 新增课程
          </el-button>
          <el-button v-if="userStore.isAdmin()" type="default" @click="openCategoryDialog()">
            <el-icon><Setting /></el-icon> 管理分类
          </el-button>
        </div>
      </div>

      <el-tabs v-if="isTeacher" v-model="activeTab" @tab-change="handleTabChange" style="margin-bottom: 16px">
        <el-tab-pane label="我的课程" name="mine" />
        <el-tab-pane label="所有课程" name="all" />
      </el-tabs>

      <el-form :inline="true" :model="query" class="search-form" v-if="!isTeacher || activeTab === 'all'">
        <el-form-item>
          <el-input v-model="query.keyword" placeholder="搜索课程名称" clearable prefix-icon="Search" />
        </el-form-item>
        <el-form-item>
          <el-select v-model="query.category" placeholder="课程分类" clearable style="width: 140px">
            <el-option v-for="c in categoryOptions" :key="c.categoryName" :label="c.categoryName" :value="c.categoryName" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="query.difficulty" placeholder="难度等级" clearable style="width: 140px">
            <el-option label="入门" :value="1" />
            <el-option label="初级" :value="2" />
            <el-option label="中级" :value="3" />
            <el-option label="高级" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchData">
            <el-icon><Search /></el-icon> 查询
          </el-button>
        </el-form-item>
      </el-form>

      <el-row :gutter="20">
        <el-col :xs="24" :sm="12" :md="8" v-for="course in tableData" :key="course.id" style="margin-bottom: 24px">
          <div class="course-card" @click="$router.push(`/course/${course.id}`)">
            <!-- 课程封面 -->
            <div class="course-cover">
              <img v-if="course.coverUrl" :src="course.coverUrl" alt="课程封面" />
              <el-icon v-else size="48"><Picture /></el-icon>
            </div>

            <!-- 课程信息 -->
            <div class="course-info">
              <div class="course-title-row">
                <h3 class="course-title">{{ course.courseName }}</h3>
                <el-tag size="small" effect="plain">{{ course.category }}</el-tag>
              </div>

              <p v-if="course.description" class="course-desc">{{ course.description.substring(0, 60) }}...</p>

              <div class="course-meta">
                <span class="meta-item">
                  <el-icon><User /></el-icon> {{ course.teacherName || '未知教师' }}
                </span>
                <span class="meta-item">
                  <el-icon><StarFilled /></el-icon> {{ course.rating || 0 }}
                </span>
                <span class="meta-item">
                  <el-icon><UserFilled /></el-icon> {{ course.studentCount || 0 }}人
                </span>
              </div>

              <div class="course-rating-bar">
                <span class="star-rating">{{ starRating(course.rating) }}</span>
                <div class="status-badges">
                  <span :class="`course-difficulty-tag difficulty-${course.difficulty}`">
                    {{ difficultyText(course.difficulty) }}
                  </span>
                  <el-tag v-if="course.status === 0" size="small" type="info">草稿</el-tag>
                  <el-tag v-else-if="course.status === 1" size="small" type="success">已发布</el-tag>
                  <el-tag v-else size="small" type="danger">已下架</el-tag>
                </div>
              </div>

              <div class="course-actions" @click.stop>
                <el-button
                  v-if="userStore.hasPermission('course:edit') && (userStore.isAdmin() || (isTeacher && activeTab === 'mine'))"
                  size="small"
                  @click="$router.push(`/course-edit/${course.id}`)"
                >
                  <el-icon><Edit /></el-icon> 编辑
                </el-button>
                <el-button
                  v-if="course.status === 0 && userStore.hasPermission('course:edit') && (userStore.isAdmin() || (isTeacher && activeTab === 'mine'))"
                  size="small"
                  type="success"
                  @click="handlePublish(course.id)"
                >
                  <el-icon><Check /></el-icon> 发布
                </el-button>
                <el-button
                  v-if="userStore.hasPermission('course:delete') && (userStore.isAdmin() || (isTeacher && activeTab === 'mine'))"
                  size="small"
                  type="danger"
                  @click="handleDelete(course.id)"
                >
                  <el-icon><Delete /></el-icon> 删除
                </el-button>
                <el-button
                  v-if="isTeacher && activeTab === 'mine'"
                  size="small"
                  type="info"
                  @click="openStudentProgress(course)"
                >
                  <el-icon><DataAnalysis /></el-icon> 学习情况
                </el-button>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>

      <el-empty v-if="tableData.length === 0" description="暂无课程数据" />

      <el-pagination
        v-if="!isTeacher || activeTab === 'all'"
        style="margin-top: 24px; justify-content: center"
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="fetchData"
      />
    </div>
    <!-- 学生学习情况对话框 -->
    <el-dialog v-model="progressDialogVisible" :title="`「${progressCourseName}」学习情况`" width="900px" destroy-on-close>
      <div v-loading="progressLoading">
        <el-empty v-if="!progressLoading && studentProgressList.length === 0" description="暂无学生选课" />
        <el-table v-else :data="studentProgressList" stripe border>
          <el-table-column prop="studentName" label="学生姓名" min-width="100" />
          <el-table-column label="学习进度" width="140" align="center">
            <template #default="{ row }">
              <el-progress :percentage="Math.round(row.progress || 0)" :stroke-width="8" :color="row.progress >= 100 ? '#67c23a' : '#409eff'" />
            </template>
          </el-table-column>
          <el-table-column label="已完成章节" width="100" align="center">
            <template #default="{ row }">{{ row.completedChapters || 0 }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 2 ? 'success' : 'warning'" size="small">{{ row.status === 2 ? '已完成' : '学习中' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="随堂测验" min-width="200">
            <template #default="{ row }">
              <div v-if="row.quizList && row.quizList.length" class="quiz-status-list">
                <div v-for="(qz, qi) in row.quizList" :key="qi" class="quiz-status-item">
                  <span class="qz-name">{{ qz.examName }}</span>
                  <el-tag v-if="qz.submitted" :type="qz.isPassed === 1 ? 'success' : 'danger'" size="small" effect="plain">
                    {{ qz.score }}/{{ qz.totalScore }}
                  </el-tag>
                  <el-tag v-else type="info" size="small" effect="plain">未提交</el-tag>
                </div>
              </div>
              <span v-else style="color:#c0c4cc">无测验</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
    <!-- 分类管理弹窗 -->
    <el-dialog v-model="categoryDialogVisible" :title="isCategoryEdit ? '编辑分类' : '新增分类'" width="500px" destroy-on-close>
      <el-form :model="categoryForm" label-width="80px">
        <el-form-item label="分类名称">
          <el-input v-model="categoryForm.categoryName" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="categoryForm.sortOrder" :min="0" placeholder="数字越小越靠前" style="width:100%" />
        </el-form-item>
      </el-form>
      <div style="margin-top: 20px">
        <div style="font-size:14px;font-weight:600;margin-bottom:12px;color:var(--color-text-primary)">已有分类</div>
        <el-table :data="categoryList" size="small" max-height="250">
          <el-table-column prop="categoryName" label="分类名称" />
          <el-table-column prop="sortOrder" label="排序号" width="80" align="center" />
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button size="small" type="primary" link @click="editCategory(row)">编辑</el-button>
              <el-button size="small" type="danger" link @click="deleteCategory(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveCategory" :loading="categorySaving">{{ isCategoryEdit ? '更新' : '添加' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { courseAPI, studentCourseAPI, dashboardAPI, courseCategoryAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Collection, Plus, Search, Picture, User, StarFilled,
  UserFilled, Edit, List, Check, Delete, DataAnalysis, Setting
} from '@element-plus/icons-vue'

const userStore = useUserStore()

const isTeacher = computed(() => userStore.isTeacher())
const activeTab = ref(isTeacher.value ? 'mine' : 'all')

const tableData = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 9, keyword: '', category: null, difficulty: null })
const categoryOptions = ref([])

// 分类管理
const categoryDialogVisible = ref(false)
const categoryForm = reactive({ id: null, categoryName: '', sortOrder: 0 })
const categoryList = ref([])
const isCategoryEdit = ref(false)
const categorySaving = ref(false)

// 学生进度
const progressDialogVisible = ref(false)
const progressCourseName = ref('')
const progressLoading = ref(false)
const studentProgressList = ref([])

const difficultyMap = { 1: '入门', 2: '初级', 3: '中级', 4: '高级' }
const difficultyText = (val) => difficultyMap[val] || '未知'

const starRating = (rating) => {
  const r = rating || 0
  const full = Math.floor(r)
  const half = r - full >= 0.5 ? 1 : 0
  const empty = 5 - full - half
  return '★'.repeat(full) + (half ? '☆' : '') + '☆'.repeat(empty)
}

const fetchTeacherCourses = async () => {
  try {
    const teacherId = userStore.userInfo?.userId
    const res = await studentCourseAPI.teacherCourses(teacherId)
    tableData.value = res.data
    total.value = 0
  } catch (e) {
    console.error('获取教师课程失败:', e)
  }
}

const fetchData = async () => {
  if (isTeacher.value && activeTab.value === 'mine') {
    await fetchTeacherCourses()
    return
  }
  try {
    const res = await courseAPI.page(query)
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (e) {
    console.error('获取课程列表失败:', e)
  }
}

const handleTabChange = (tab) => {
  if (tab === 'mine') {
    fetchTeacherCourses()
  } else {
    query.page = 1
    fetchData()
  }
}

onMounted(() => {
  fetchData()
  loadCategories()
})

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该课程？')
    await courseAPI.delete(id)
    ElMessage.success('删除成功')
    fetchTeacherCourses()
  } catch (e) {
    if (e !== 'cancel') console.error('删除课程失败:', e)
  }
}

const openStudentProgress = async (course) => {
  progressDialogVisible.value = true
  progressCourseName.value = course.courseName
  progressLoading.value = true
  studentProgressList.value = []
  try {
    const res = await dashboardAPI.courseStudents(course.id)
    studentProgressList.value = res.data || []
  } catch (e) { console.error('获取学习情况失败:', e) }
  finally { progressLoading.value = false }
}

const handlePublish = async (id) => {
  try {
    await ElMessageBox.confirm('确认发布该课程？发布后将对学生可见', '发布确认', { type: 'success' })
    await courseAPI.publish(id)
    ElMessage.success('发布成功')
    fetchData()
  } catch (e) {
    if (e !== 'cancel') console.error('发布课程失败:', e)
  }
}

const loadCategories = async () => {
  try {
    const res = await courseCategoryAPI.list()
    categoryList.value = res.data || []
    categoryOptions.value = res.data || []
  } catch (e) {
    console.error('加载分类列表失败:', e)
  }
}

const openCategoryDialog = () => {
  isCategoryEdit.value = false
  categoryForm.id = null
  categoryForm.categoryName = ''
  categoryForm.sortOrder = 0
  categoryDialogVisible.value = true
}

const editCategory = (row) => {
  isCategoryEdit.value = true
  categoryForm.id = row.id
  categoryForm.categoryName = row.categoryName
  categoryForm.sortOrder = row.sortOrder
  categoryDialogVisible.value = true
}

const saveCategory = async () => {
  categorySaving.value = true
  try {
    if (isCategoryEdit.value) {
      await courseCategoryAPI.update(categoryForm)
      ElMessage.success('更新成功')
    } else {
      await courseCategoryAPI.add({ categoryName: categoryForm.categoryName, sortOrder: categoryForm.sortOrder })
      ElMessage.success('添加成功')
    }
    categoryDialogVisible.value = false
    await loadCategories()
  } catch (e) {
    console.error('保存分类失败:', e)
  } finally {
    categorySaving.value = false
  }
}

const deleteCategory = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该分类？删除后不可恢复', '删除确认', { type: 'warning' })
    await courseCategoryAPI.delete(id)
    ElMessage.success('删除成功')
    await loadCategories()
  } catch (e) {
    if (e !== 'cancel') console.error('删除分类失败:', e)
  }
}
</script>

<style scoped>
.search-form {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--color-divider);
}

.course-card {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: pointer;
  box-shadow: var(--shadow-sm);
}

.course-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-lg);
}

.course-cover {
  position: relative;
  width: 100%;
  height: 170px;
  background: var(--color-primary-light);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--primary-color);
  overflow: hidden;
}

.course-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.course-card:hover .course-cover img {
  transform: scale(1.05);
}

.course-info {
  padding: 16px;
}

.course-title-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 8px;
}

.status-badges {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.course-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0;
  line-height: 1.4;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-desc {
  color: var(--text-secondary);
  font-size: 13px;
  margin: 8px 0 12px;
  line-height: 1.5;
  height: 40px;
  overflow: hidden;
}

.course-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 10px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--text-muted);
}

.course-rating-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.star-rating {
  color: #FFC107;
  font-size: 14px;
  letter-spacing: 2px;
}

.course-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}

.quiz-status-list { display: flex; flex-direction: column; gap: 4px; }
.quiz-status-item { display: flex; align-items: center; justify-content: space-between; font-size: 12px; }
.qz-name { color: #606266; max-width: 140px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

</style>
