<template>
  <div class="enrollment-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="page-title">
        <el-icon :size="24"><Notebook /></el-icon>
        <span>选课管理</span>
      </div>
      <p class="page-subtitle">
        {{ userStore.isAdmin() ? '查询并管理学生的课程选修与学习进度' : '管理你的课程选修与学习进度' }}
      </p>
    </div>

    <!-- ====== 管理员视图 ====== -->
    <template v-if="userStore.isAdmin()">
      <el-form :inline="true" class="admin-search-form" @submit.prevent="fetchAdminEnrollments">
        <el-form-item>
          <el-input v-model="adminQuery.studentName" placeholder="学生姓名" clearable />
        </el-form-item>
        <el-form-item>
          <el-input v-model="adminQuery.courseName" placeholder="课程名称" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchAdminEnrollments">查询</el-button>
          <el-button @click="resetAdminQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <section class="section admin-table">
        <div class="section-header">
          <h2 class="section-title">学生选课记录</h2>
          <span class="section-count">共 {{ adminTotal }} 条记录</span>
        </div>
        <el-empty v-if="!adminEnrollments.length && !adminLoading" description="暂无选课记录" />
        <el-table v-else :data="adminEnrollments" v-loading="adminLoading" stripe>
          <el-table-column prop="studentName" label="学生姓名" width="120" />
          <el-table-column prop="courseName" label="课程名称" min-width="180" />
          <el-table-column label="学习进度" width="180">
            <template #default="{ row }">
              <el-progress :percentage="Math.round(row.progress || 0)" />
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="报名时间" width="160">
            <template #default="{ row }">{{ formatDate(row.enrollTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="danger" text @click="handleAdminUnenroll(row)">退课</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          v-if="adminTotal > 0"
          class="pagination"
          v-model:current-page="adminQuery.page"
          :page-size="adminQuery.size"
          :total="adminTotal"
          layout="prev, pager, next, jumper"
          @current-change="fetchAdminEnrollments"
        />
      </section>
    </template>

    <!-- ====== 学生视图 ====== -->
    <template v-if="!userStore.isAdmin()">
      <!-- Tab 切换 -->
      <div class="tabs-bar">
        <button :class="['tab-btn', { active: activeTab === 'mine' }]" @click="activeTab = 'mine'">
          <el-icon :size="16"><Collection /></el-icon> 我的课程
          <span v-if="enrollments.length" class="tab-badge">{{ enrollments.length }}</span>
        </button>
        <button :class="['tab-btn', { active: activeTab === 'all' }]" @click="activeTab = 'all'">
          <el-icon :size="16"><Reading /></el-icon> 所有课程
        </button>
      </div>

      <!-- ====== 我的课程 Tab ====== -->
      <template v-if="activeTab === 'mine'">
        <section class="section enrolled-section">
          <div class="section-header">
            <h2 class="section-title">正在学习</h2>
            <span class="section-count">{{ enrollments.length }} 门</span>
          </div>

          <el-empty v-if="!enrollments.length" description="暂未选修任何课程">
            <el-button type="primary" @click="activeTab = 'all'">浏览课程</el-button>
          </el-empty>

          <div v-else class="enrolled-card-list">
            <div v-for="row in enrollments" :key="row.courseId" class="enrolled-card">
              <!-- 封面 -->
              <div :class="['enrolled-card-cover', coverGradientClass(row)]">
                <img v-if="row.coverUrl" :src="row.coverUrl" class="card-cover-img" :alt="row.courseName" />
                <div v-else class="cover-placeholder">
                  <el-icon :size="36" color="rgba(255,255,255,0.85)"><Collection /></el-icon>
                </div>
              </div>

              <!-- 信息 -->
              <div class="enrolled-card-info">
                <h3 class="enrolled-card-name" :title="row.courseName">{{ row.courseName }}</h3>
                <div class="enrolled-card-progress">
                  <div class="progress-label">
                    <span>学习进度</span><span>{{ Math.round(row.progress || 0) }}%</span>
                  </div>
                  <div class="progress-bar-track">
                    <div class="progress-bar-fill" :style="{ width: (row.progress || 0) + '%' }" />
                  </div>
                </div>
                <div class="enrolled-card-time">
                  <el-icon :size="14"><Clock /></el-icon>
                  <span>{{ formatDate(row.enrollTime) }}</span>
                </div>
              </div>

              <!-- 操作 -->
              <div class="enrolled-card-actions">
                <div class="actions-top-row">
                  <el-tag :type="statusTagType(row.status)" :class="['status-tag', `status-tag--${row.status}`]" size="small">
                    {{ statusText(row.status) }}
                  </el-tag>
                  <div class="rating-wrap">
                    <template v-if="row.rating">
                      <el-rate v-model="row.rating" disabled :size="14" text-color="#FAAD14" />
                    </template>
                    <span v-else class="no-rating">未评分</span>
                    <el-button class="rate-btn" size="small" text type="primary" @click="openRateDialog(row)">
                      {{ row.rating ? '修改' : '去评分' }}
                    </el-button>
                  </div>
                </div>
                <div class="actions-main-row">
                  <el-button type="primary" size="small" class="btn-continue" @click="continueLearning(row)">
                    <el-icon :size="14"><RefreshRight v-if="row.status === 2" /><VideoPlay v-else /></el-icon>
                    {{ row.status === 2 ? '再学一遍' : '继续学习' }}
                  </el-button>
                  <el-button size="small" class="btn-detail" @click="goToDetail(row)">
                    <el-icon :size="14"><InfoFilled /></el-icon> 详情
                  </el-button>
                  <el-button class="btn-unenroll" size="small" @click="handleUnenroll(row)">
                    <el-icon :size="12"><CircleClose /></el-icon> 退课
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 学习记录时间线 -->
        <section class="section timeline-section" v-if="recentRecords.length">
          <div class="section-header">
            <h2 class="section-title">
              <el-icon :size="18" style="margin-right: 6px; vertical-align: -2px;"><Timer /></el-icon> 最近学习记录
            </h2>
          </div>
          <el-timeline class="record-timeline">
            <el-timeline-item
              v-for="record in recentRecords"
              :key="record.id"
              :type="record.type"
              :icon="record.icon"
              :timestamp="formatDate(record.time)"
              placement="top"
            >
              <span class="timeline-content">{{ record.content }}</span>
            </el-timeline-item>
          </el-timeline>
        </section>
      </template>

      <!-- ====== 所有课程 Tab ====== -->
      <template v-if="activeTab === 'all'">
        <section class="section recommend-section" v-if="recommendCourses.length">
          <div class="section-header">
            <h2 class="section-title">推荐课程</h2>
          </div>
          <div class="recommend-grid">
            <div
              v-for="c in recommendCourses"
              :key="'rec-' + c.id"
              class="recommend-card"
              @click="goToDetailById(c.id)"
            >
              <div :class="['recommend-card-cover', coverGradientClass(c)]">
                <img v-if="c.coverUrl" :src="c.coverUrl" class="card-cover-img" :alt="c.courseName" />
                <div v-else class="cover-placeholder">
                  <el-icon :size="28" color="rgba(255,255,255,0.85)"><Star /></el-icon>
                </div>
              </div>
              <div class="recommend-card-body">
                <h4 class="recommend-card-name" :title="c.courseName">{{ c.courseName }}</h4>
                <div class="recommend-card-meta">
                  <span>{{ c.category }}</span>
                  <span class="meta-divider">|</span>
                  <span class="meta-rating">⭐ {{ c.rating || '-' }}</span>
                </div>
                <div class="recommend-card-stats">
                  <el-icon :size="13"><User /></el-icon>
                  <span>{{ c.enrollCount || c.studentCount || '--' }} 人学过</span>
                </div>
                <el-button v-if="enrolledCourseIds.includes(c.id)" class="enrolled-badge" size="small" disabled @click.stop>
                  <el-icon :size="14" class="check-icon"><CircleCheckFilled /></el-icon> 已选
                </el-button>
                <el-button v-else size="small" type="primary" class="enroll-action-btn" @click.stop="handleEnroll(c.id)">选课</el-button>
              </div>
            </div>
          </div>
        </section>

        <section class="section all-courses-section">
          <div class="section-header">
            <h2 class="section-title">全部课程</h2>
          </div>
          <!-- 筛选栏 -->
          <div class="filter-bar">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索课程名称"
              clearable
              class="filter-search"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-select v-model="filterCategory" placeholder="课程分类" clearable class="filter-select">
              <el-option label="全部" value="" />
              <el-option
                v-for="c in categoryOptions"
                :key="c.categoryName"
                :label="c.categoryName"
                :value="c.categoryName"
              />
            </el-select>
            <el-select v-model="filterDifficulty" placeholder="难度等级" clearable class="filter-select">
              <el-option
                v-for="d in difficultyOptions"
                :key="d.value"
                :label="d.label"
                :value="d.value"
              />
            </el-select>
            <el-button type="primary" @click="currentPage = 1; fetchAllCourses()">
              <el-icon><Search /></el-icon> 查询
            </el-button>
          </div>
          <div class="recommend-grid">
            <div
              v-for="c in filteredAllCourses"
              :key="'all-' + c.id"
              class="recommend-card"
              @click="goToDetailById(c.id)"
            >
              <div :class="['recommend-card-cover', coverGradientClass(c)]">
                <img v-if="c.coverUrl" :src="c.coverUrl" class="card-cover-img" :alt="c.courseName" />
                <div v-else class="cover-placeholder">
                  <el-icon :size="28" color="rgba(255,255,255,0.85)"><Reading /></el-icon>
                </div>
              </div>
              <div class="recommend-card-body">
                <h4 class="recommend-card-name" :title="c.courseName">{{ c.courseName }}</h4>
                <div class="recommend-card-meta">
                  <span>{{ c.category }}</span>
                  <span class="meta-divider">|</span>
                  <span class="meta-rating">⭐ {{ c.rating || '-' }}</span>
                  <span class="meta-divider">|</span>
                  <span>{{ c.teacherName || '未知教师' }}</span>
                </div>
                <div class="recommend-card-stats">
                  <el-icon :size="13"><User /></el-icon>
                  <span>{{ c.enrollCount || c.studentCount || '--' }} 人学过</span>
                </div>
                <el-button v-if="enrolledCourseIds.includes(c.id)" class="enrolled-badge" size="small" disabled @click.stop>
                  <el-icon :size="14" class="check-icon"><CircleCheckFilled /></el-icon> 已选
                </el-button>
                <el-button v-else size="small" type="primary" class="enroll-action-btn" @click.stop="handleEnroll(c.id)">选课</el-button>
              </div>
            </div>
          </div>
          <el-pagination
            class="pagination"
            :current-page="currentPage"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next, jumper"
            @current-change="handlePageChange"
          />
        </section>
      </template>
    </template>

    <!-- ====== 评分对话框 ====== -->
    <el-dialog title="课程评分" v-model="rateDialogVisible" width="420px" destroy-on-close>
      <div class="rate-dialog-body">
        <p class="rate-dialog-course">{{ currentCourse.courseName }}</p>
        <el-form label-width="60px">
          <el-form-item label="评分">
            <el-rate v-model="rateForm.rating" show-text :texts="['很差', '较差', '一般', '不错', '非常好']" />
          </el-form-item>
          <el-form-item label="评价">
            <el-input
              v-model="rateForm.ratingContent"
              type="textarea"
              :rows="3"
              placeholder="请输入您的评价（可选）"
              maxlength="200"
              show-word-limit
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="rateDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRating">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { Notebook } from '@element-plus/icons-vue'
import { courseAPI, studentCourseAPI, courseRecommendAPI, courseCategoryAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { formatDate } from '@/utils/format'
import {
  InfoFilled, Collection, Clock, Star, User, Reading,
  CircleCheckFilled, VideoPlay, CircleClose, Timer, RefreshRight, Search
} from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()
const studentId = ref(userStore.isAdmin() ? '' : (userStore.userInfo?.userId || ''))
const activeTab = ref('mine')
const enrollments = ref([])
const recommendCourses = ref([])
const allCourses = ref([])
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const recentRecords = ref([])
const enrolledCourseIds = computed(() => enrollments.value.filter(e => e.status !== 0).map(e => e.courseId))

// 筛选
const searchKeyword = ref('')
const filterCategory = ref('')
const filterDifficulty = ref('')
const categoryOptions = ref([])
const difficultyOptions = [
  { label: '全部难度', value: '' },
  { label: '入门', value: 1 },
  { label: '初级', value: 2 },
  { label: '中级', value: 3 },
  { label: '高级', value: 4 }
]
const filteredAllCourses = computed(() => {
  return allCourses.value.filter(c => {
    if (searchKeyword.value && !c.courseName?.includes(searchKeyword.value)) return false
    if (filterCategory.value && c.category !== filterCategory.value) return false
    if (filterDifficulty.value !== '' && filterDifficulty.value !== null && c.difficulty !== filterDifficulty.value) return false
    return true
  })
})

// 管理员
const adminEnrollments = ref([])
const adminLoading = ref(false)
const adminQuery = reactive({ page: 1, size: 10, studentName: '', courseName: '' })
const adminTotal = ref(0)

// 评分
const rateDialogVisible = ref(false)
const currentCourse = ref({})
const rateForm = ref({ rating: 3, ratingContent: '' })

const coverGradientClass = (course) => {
  const id = course?.categoryId || course?.courseId % 5
  switch (Number(id) % 5) {
    case 1: return 'cover-gradient-blue'
    case 2: return 'cover-gradient-purple'
    case 3: return 'cover-gradient-orange'
    case 4: return 'cover-gradient-teal'
    default: return 'cover-gradient-default'
  }
}

const statusText = (status) => ({ 1: '学习中', 2: '已完成' }[status] || '学习中')
const statusTagType = (status) => ({ 1: 'warning', 2: 'success' }[status] || 'info')

onMounted(async () => {
  try {
    courseCategoryAPI.list().then(res => { categoryOptions.value = res.data || [] })

    if (userStore.isAdmin()) {
      await fetchAdminEnrollments()
    } else {
      await fetchEnrollments()
      const rec = await courseRecommendAPI.recommend({ studentId: studentId.value, limit: 4 })
      recommendCourses.value = rec.data
      await fetchAllCourses()
    }
  } catch (e) {
    console.error('加载选课页面失败:', e)
  }
})

const fetchEnrollments = async () => {
  try {
    const res = await studentCourseAPI.list({ studentId: studentId.value })
    enrollments.value = res.data

    // 生成学习记录时间线
    recentRecords.value = (res.data || [])
      .filter(r => r.enrollTime)
      .sort((a, b) => new Date(b.enrollTime) - new Date(a.enrollTime))
      .slice(0, 5)
      .map(r => ({
        id: r.id,
        content: r.status === 2
          ? `完成学习《${r.courseName || '未知课程'}》`
          : `参加《${r.courseName || '未知课程'}》`,
        time: r.status === 2 && r.finishTime ? r.finishTime : r.enrollTime,
        type: r.status === 2 ? 'success' : 'primary',
        icon: r.status === 2 ? 'Checked' : 'Reading'
      }))
  } catch (e) {
    console.error('获取选课记录失败:', e)
  }
}

const fetchAllCourses = async () => {
  try {
    const res = await courseAPI.page({ page: currentPage.value, size: pageSize.value, status: 1 })
    allCourses.value = res.data.records
    total.value = res.data.total
  } catch (e) {
    console.error('获取课程列表失败:', e)
  }
}

const handlePageChange = (page) => { currentPage.value = page; fetchAllCourses() }

const handleEnroll = async (courseId) => {
  try {
    await studentCourseAPI.enroll({ studentId: studentId.value, courseId })
    ElMessage.success('选课成功')
    fetchEnrollments()
  } catch (e) {
    console.error('选课失败:', e)
  }
}

const handleUnenroll = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要退课「${row.courseName}」吗？`, '提示', { type: 'warning' })
    await studentCourseAPI.unenroll({ studentId: studentId.value, courseId: row.courseId })
    ElMessage.success('退课成功')
    fetchEnrollments()
    fetchRecommendCourses()
    fetchAllCourses()
  } catch (e) {
    if (e !== 'cancel') console.error('退课失败:', e)
  }
}

const openRateDialog = (row) => {
  currentCourse.value = row
  rateForm.value = { rating: row.rating || 3, ratingContent: row.ratingContent || '' }
  rateDialogVisible.value = true
}

const submitRating = async () => {
  try {
    if (!rateForm.value.rating) { ElMessage.warning('请选择评分'); return }
    await studentCourseAPI.rate({
      studentId: studentId.value, courseId: currentCourse.value.courseId,
      rating: rateForm.value.rating, ratingContent: rateForm.value.ratingContent
    })
    ElMessage.success('评分成功')
    rateDialogVisible.value = false
    fetchEnrollments()
    fetchRecommendCourses()
    fetchAllCourses()
  } catch (e) {
    console.error('评分失败:', e)
  }
}

const fetchRecommendCourses = async () => {
  try {
    const rec = await courseRecommendAPI.recommend({ studentId: studentId.value, limit: 4 })
    recommendCourses.value = rec.data
  } catch (e) { console.error('获取推荐课程失败:', e) }
}

const fetchAdminEnrollments = async () => {
  adminLoading.value = true
  try {
    const params = { page: adminQuery.page, size: adminQuery.size }
    if (adminQuery.studentName) params.studentName = adminQuery.studentName
    if (adminQuery.courseName) params.courseName = adminQuery.courseName
    const res = await studentCourseAPI.pageAll(params)
    adminEnrollments.value = res.data.records || []
    adminTotal.value = res.data.total || 0
  } catch (e) { console.error('获取学生选课记录失败:', e); ElMessage.error('获取学生选课记录失败') }
  finally { adminLoading.value = false }
}

const resetAdminQuery = () => { adminQuery.page = 1; adminQuery.studentName = ''; adminQuery.courseName = ''; fetchAdminEnrollments() }
const handleAdminUnenroll = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要为学生 ${row.studentName || row.studentId} 退课「${row.courseName}」吗？`, '提示', { type: 'warning' })
    await studentCourseAPI.unenroll({ studentId: row.studentId, courseId: row.courseId })
    ElMessage.success('退课成功')
    fetchAdminEnrollments()
  } catch (e) { if (e !== 'cancel') console.error('退课失败:', e) }
}

const continueLearning = (row) => router.push(`/learn/${row.courseId}`)
const goToDetail = (row) => router.push(`/course/${row.courseId}`)
const goToDetailById = (courseId) => router.push(`/course/${courseId}`)
</script>

<style scoped>
/* ===== 页面容器 ===== */
.enrollment-page { max-width: 1200px; margin: 0 auto; padding: var(--spacing-2xl) var(--spacing-xl); }
.page-header { margin-bottom: var(--spacing-2xl); }
.page-header .page-title {
  font-size: var(--font-size-xl); font-weight: var(--font-weight-bold);
  color: var(--color-text-primary); display: flex; align-items: center; gap: 8px;
}
.page-subtitle { font-size: var(--font-size-sm); color: var(--color-text-secondary); margin-top: var(--spacing-xs); }
.admin-search-form { margin-bottom: var(--spacing-xl); }

/* ===== Tab 栏 ===== */
.tabs-bar {
  display: flex; gap: 0; margin-bottom: var(--spacing-2xl);
  background: var(--color-bg-card); border-radius: var(--radius-lg);
  padding: 4px; box-shadow: var(--shadow-sm);
}
.tab-btn {
  flex: 1; padding: 10px 20px; border: none; border-radius: var(--radius-md);
  background: transparent; cursor: pointer; font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium); color: var(--color-text-secondary);
  display: flex; align-items: center; justify-content: center; gap: 6px;
  transition: all var(--transition-fast);
}
.tab-btn:hover { color: var(--color-text-primary); }
.tab-btn.active { background: var(--color-primary); color: #fff; }
.tab-badge {
  background: rgba(255,255,255,0.3); color: inherit; font-size: 11px;
  padding: 1px 7px; border-radius: var(--radius-full); font-weight: var(--font-weight-semibold);
}

/* ===== Section ===== */
.section { margin-bottom: var(--spacing-3xl); }
.section-header {
  display: flex; align-items: center; gap: var(--spacing-md);
  margin-bottom: var(--spacing-xl);
}
.section-title {
  font-size: var(--font-size-lg); font-weight: var(--font-weight-bold);
  color: var(--color-text-primary);
}
.section-count {
  font-size: var(--font-size-xs); font-weight: var(--font-weight-medium);
  color: var(--color-text-secondary); background: var(--color-bg-page);
  padding: 2px 10px; border-radius: var(--radius-full);
}

/* ===== 已选课程卡片 ===== */
.enrolled-card-list { display: flex; flex-direction: column; gap: var(--spacing-lg); }
.enrolled-card {
  display: flex; align-items: stretch; background: var(--color-bg-card);
  border-radius: var(--radius-lg); box-shadow: var(--shadow-card); overflow: hidden;
  transition: box-shadow var(--transition-normal);
}
.enrolled-card:hover { box-shadow: var(--shadow-md); }
.enrolled-card-cover {
  width: 180px; min-height: 140px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center; overflow: hidden;
}
.cover-placeholder { display: flex; align-items: center; justify-content: center; width: 100%; height: 100%; }
.card-cover-img { width: 100%; height: 100%; object-fit: cover; }
.cover-gradient-blue   { background: #667eea; }
.cover-gradient-purple { background: #f5576c; }
.cover-gradient-orange { background: #fa709a; }
.cover-gradient-teal   { background: #43e97b; }
.cover-gradient-default { background: var(--color-primary); }

.enrolled-card-info {
  flex: 1; padding: var(--spacing-lg) var(--spacing-xl);
  display: flex; flex-direction: column; justify-content: center; gap: var(--spacing-md); min-width: 0;
}
.enrolled-card-name {
  font-size: var(--font-size-md); font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.enrolled-card-progress { width: 100%; max-width: 400px; }
.progress-label {
  display: flex; justify-content: space-between; font-size: var(--font-size-xs);
  color: var(--color-text-secondary); margin-bottom: 4px;
}
.progress-bar-track {
  width: 100%; height: 6px; background: var(--color-border-light);
  border-radius: var(--radius-full); overflow: hidden;
}
.progress-bar-fill {
  height: 100%; background: var(--color-primary);
  border-radius: var(--radius-full); transition: width var(--transition-normal);
}
.enrolled-card-time {
  display: flex; align-items: center; gap: var(--spacing-xs);
  font-size: var(--font-size-xs); color: var(--color-text-secondary);
}

.enrolled-card-actions {
  display: flex; flex-direction: column; align-items: stretch; justify-content: center;
  gap: var(--spacing-sm); padding: var(--spacing-lg) var(--spacing-xl);
  flex-shrink: 0; min-width: 200px;
}
.actions-top-row { display: flex; align-items: center; justify-content: space-between; gap: var(--spacing-sm); }
.status-tag { font-weight: var(--font-weight-medium); flex-shrink: 0; }
.rating-wrap { display: flex; align-items: center; gap: 4px; flex-wrap: nowrap; }
.no-rating { font-size: var(--font-size-xs); color: var(--color-text-placeholder); line-height: 1; white-space: nowrap; }
.rate-btn { font-size: var(--font-size-xs); padding: 0; height: auto; line-height: 1; white-space: nowrap; }
.actions-main-row { display: flex; gap: var(--spacing-sm); }
.btn-continue { flex: 3; justify-content: center; }
.btn-detail { flex: 2; justify-content: center; }
.btn-unenroll {
  flex: 1; justify-content: center; color: var(--color-danger); background: transparent;
  border: 1px solid var(--color-danger-light); border-radius: var(--radius-sm);
  font-size: var(--font-size-xs); font-weight: var(--font-weight-medium);
  padding: 4px 8px; transition: all var(--transition-fast); min-width: 48px;
}
.btn-unenroll:hover { background: var(--color-danger-light); border-color: var(--color-danger-light); }

/* ===== 时间线 ===== */
.timeline-section { background: var(--color-bg-card); border-radius: var(--radius-lg); box-shadow: var(--shadow-card); padding: var(--spacing-xl) var(--spacing-2xl); }
.record-timeline { padding-left: 8px; }
.timeline-content { font-size: var(--font-size-base); color: var(--color-text-regular); }

/* ===== 课程卡片网格 ===== */
.recommend-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: var(--spacing-lg); }
.recommend-card {
  background: var(--color-bg-card); border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card); overflow: hidden; cursor: pointer;
  transition: transform var(--transition-normal), box-shadow var(--transition-normal);
}
.recommend-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); }
.recommend-card-cover { height: 100px; display: flex; align-items: center; justify-content: center; overflow: hidden; }
.recommend-card-body { padding: var(--spacing-md) var(--spacing-lg) var(--spacing-lg); }
.recommend-card-name {
  font-size: var(--font-size-base); font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-bottom: var(--spacing-xs);
}
.recommend-card-meta { font-size: var(--font-size-xs); color: var(--color-text-secondary); display: flex; align-items: center; gap: 4px; flex-wrap: wrap; }
.meta-divider { color: var(--color-text-placeholder); }
.meta-rating { color: var(--color-warning); }
.recommend-card-stats { display: flex; align-items: center; gap: 4px; font-size: var(--font-size-xs); color: var(--color-text-secondary); margin-top: var(--spacing-sm); margin-bottom: var(--spacing-sm); }
.enrolled-badge { color: var(--color-success); background: var(--color-success-light); border: 1px solid transparent; border-radius: var(--radius-sm); font-size: var(--font-size-xs); font-weight: var(--font-weight-medium); }
.enrolled-badge .check-icon { margin-right: 2px; }
.enroll-action-btn { width: 100%; border-radius: var(--radius-sm); font-weight: var(--font-weight-medium); }

.pagination { display: flex; justify-content: center; margin-top: var(--spacing-xl); }
.rate-dialog-body { padding: 0 var(--spacing-sm); }
.rate-dialog-course { font-size: var(--font-size-md); font-weight: var(--font-weight-semibold); color: var(--color-text-primary); margin-bottom: var(--spacing-lg); padding-bottom: var(--spacing-md); border-bottom: 1px solid var(--color-divider); }
.admin-table { margin-bottom: var(--spacing-4xl); }

/* ===== 筛选栏 ===== */
.filter-bar {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  margin-bottom: var(--spacing-xl);
  flex-wrap: wrap;
}
.filter-search { width: 240px; }
.filter-select { width: 160px; }

@media (max-width: 1100px) { .recommend-grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 768px) {
  .recommend-grid { grid-template-columns: repeat(2, 1fr); }
  .enrolled-card { flex-direction: column; }
  .enrolled-card-cover { width: 100%; min-height: 100px; }
  .enrolled-card-actions { flex-direction: row; flex-wrap: wrap; align-items: center; justify-content: flex-start; }
}
</style>
