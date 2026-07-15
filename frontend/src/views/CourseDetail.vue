<template>
  <div v-loading="loading" class="course-detail-page">
    <div v-if="course" class="course-detail-wrap">
      <!-- ===== 顶部课程头图区 ===== -->
      <div class="course-hero" :style="heroBgStyle">
        <div class="course-hero-overlay"></div>
        <div class="course-hero-content">
          <div class="course-breadcrumb">
            <el-icon size="14"><ArrowLeft /></el-icon>
            <span class="back-link" @click="handleBack">返回</span>
            <span class="breadcrumb-divider">/</span>
            <span class="breadcrumb-current">课程详情</span>
          </div>
          <div class="course-hero-main">
            <div class="course-hero-info">
              <div class="course-tags-row">
                <el-tag size="small" effect="plain" class="category-tag">{{ course.category || '暂无分类' }}</el-tag>
                <span :class="['difficulty-badge', `difficulty-${course.difficulty}`]">
                  {{ difficultyText(course.difficulty) }}
                </span>
                <el-tag v-if="course.status === 1" size="small" type="success" effect="light">已发布</el-tag>
                <el-tag v-else-if="course.status === 0" size="small" type="info" effect="light">草稿</el-tag>
              </div>
              <h1 class="course-title">{{ course.courseName }}</h1>
              <div class="course-hero-meta">
                <span class="hero-meta-item">
                  <el-icon size="16"><User /></el-icon>
                  {{ course.teacherName || '未知教师' }}
                </span>
                <span class="hero-meta-item">
                  <el-icon size="16"><StarFilled /></el-icon>
                  {{ course.rating || 0 }} 分
                </span>
                <span class="hero-meta-item">
                  <el-icon size="16"><UserFilled /></el-icon>
                  {{ course.studentCount || 0 }} 人在学
                </span>
                <span class="hero-meta-item">
                  <el-icon size="16"><Clock /></el-icon>
                  {{ course.totalHours || 0 }} 课时
                </span>
              </div>
            </div>
            <!-- 操作按钮 -->
            <div class="course-hero-actions">
              <el-button
                v-if="userStore.isStudent() && isEnrolled"
                type="primary"
                size="large"
                @click="startLearning"
                class="hero-btn primary"
              >
                <el-icon size="18"><VideoPlay /></el-icon>
                开始学习
              </el-button>
              <el-button
                v-if="userStore.isStudent() && !isEnrolled"
                type="primary"
                size="large"
                @click="handleEnroll"
                class="hero-btn primary"
              >
                <el-icon size="18"><Plus /></el-icon>
                立即选课
              </el-button>
              <el-button
                v-if="checkIsCreator()"
                size="large"
                @click="goToEdit"
                class="hero-btn"
              >
                <el-icon size="16"><Edit /></el-icon>
                编辑课程
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- ===== 主体内容区 ===== -->
      <div class="course-body">
        <el-row :gutter="24">
          <!-- 左侧主内容 -->
          <el-col :xs="24" :lg="17">
            <!-- 课程简介 -->
            <div class="content-card animate-fade-in">
              <div class="card-title">
                <el-icon size="18"><Document /></el-icon>
                <span>课程简介</span>
              </div>
              <p class="course-desc">{{ course.description || '暂无简介' }}</p>
            </div>

            <!-- 章节大纲 -->
            <div class="content-card animate-fade-in" style="animation-delay: 0.1s">
              <div class="card-title">
                <el-icon size="18"><List /></el-icon>
                <span>章节大纲</span>
                <el-tag size="small" type="info" effect="plain" class="chapter-count">{{ chapters.length }} 章</el-tag>
              </div>
              <div v-if="chapters.length" class="chapter-tree-wrap">
                <el-tree
                  :data="chapters"
                  :props="{ label: 'chapterName', children: 'children' }"
                  default-expand-all
                  :expand-on-click-node="false"
                >
                  <template #default="{ node, data }">
                    <div class="chapter-node">
                      <el-icon size="14" class="chapter-icon">
                        <component :is="data.children?.length ? FolderOpened : Document" />
                      </el-icon>
                      <span class="chapter-name">{{ node.label }}</span>
                    </div>
                  </template>
                </el-tree>
              </div>
              <el-empty v-else description="暂无章节" :image-size="80" />
            </div>

            <!-- 学生评价 -->
            <div class="content-card animate-fade-in" style="animation-delay: 0.15s">
              <div class="card-title">
                <el-icon size="18"><StarFilled /></el-icon>
                <span>学生评价</span>
                <span class="rating-count">（{{ ratings.length }} 条）</span>
                <el-button
                  v-if="userStore.isStudent() && isEnrolled"
                  class="rate-action-btn"
                  type="primary"
                  size="small"
                  text
                  @click="openRateDialog"
                >
                  {{ myRating ? '修改评分' : '去评分' }}
                </el-button>
              </div>
              <div v-if="ratings.length" class="rating-list">
                <div v-for="r in ratings" :key="r.id" class="rating-item">
                  <div class="rating-header">
                    <div class="rating-user">
                      <el-avatar :size="32" :src="r.studentAvatar" />
                      <span class="rating-user-name">{{ r.studentName || '未知学生' }}</span>
                    </div>
                    <div class="rating-meta">
                      <el-rate v-model="r.rating" disabled :size="14" />
                      <span class="rating-time">{{ r.ratingTime ? formatDate(r.ratingTime) : '' }}</span>
                    </div>
                  </div>
                  <p v-if="r.ratingContent" class="rating-content">{{ r.ratingContent }}</p>
                </div>
              </div>
              <el-empty v-else description="暂无评价" :image-size="80" />
            </div>
          </el-col>

          <!-- 右侧侧边栏 -->
          <el-col :xs="24" :lg="7">
            <!-- 课程信息卡片 -->
            <div class="sidebar-card animate-fade-in">
              <div class="card-title">
                <el-icon size="18"><InfoFilled /></el-icon>
                <span>课程信息</span>
              </div>
              <div class="info-list">
                <div class="info-item">
                  <div class="info-item-label">
                    <el-icon size="14"><User /></el-icon>
                    <span>授课教师</span>
                  </div>
                  <div class="info-item-value">{{ course.teacherName || '-' }}</div>
                </div>
                <div class="info-item">
                  <div class="info-item-label">
                    <el-icon size="14"><Grid /></el-icon>
                    <span>分类</span>
                  </div>
                  <div class="info-item-value">{{ course.category || '-' }}</div>
                </div>
                <div class="info-item">
                  <div class="info-item-label">
                    <el-icon size="14"><TrendCharts /></el-icon>
                    <span>难度</span>
                  </div>
                  <div class="info-item-value">{{ difficultyText(course.difficulty) }}</div>
                </div>
                <div class="info-item">
                  <div class="info-item-label">
                    <el-icon size="14"><Clock /></el-icon>
                    <span>总课时</span>
                  </div>
                  <div class="info-item-value">{{ course.totalHours || 0 }} 小时</div>
                </div>
                <div class="info-item">
                  <div class="info-item-label">
                    <el-icon size="14"><UserFilled /></el-icon>
                    <span>学生数</span>
                  </div>
                  <div class="info-item-value">{{ course.studentCount || 0 }} 人</div>
                </div>
                <div class="info-item">
                  <div class="info-item-label">
                    <el-icon size="14"><Calendar /></el-icon>
                    <span>发布时间</span>
                  </div>
                  <div class="info-item-value">{{ formatDate(course.publishTime) }}</div>
                </div>
              </div>
            </div>

            <!-- 发布操作（仅创作者可见） -->
            <div v-if="course.status === 0 && checkIsCreator()" class="sidebar-card animate-fade-in" style="animation-delay: 0.1s">
              <div class="publish-tip">
                <el-icon size="20" color="#E6A23C"><WarningFilled /></el-icon>
                <div class="publish-tip-text">
                  <div class="publish-tip-title">课程未发布</div>
                  <div class="publish-tip-desc">发布后学生才能看到并选课</div>
                </div>
              </div>
              <el-button type="success" style="width:100%;margin-top:12px" @click="handlePublish">
                <el-icon><Check /></el-icon> 发布课程
              </el-button>
            </div>

            <!-- 推荐课程 -->
            <div v-if="recommendCourses.length" class="sidebar-card animate-fade-in" style="animation-delay: 0.2s">
              <div class="card-title">
                <el-icon size="18"><Star /></el-icon>
                <span>推荐课程</span>
              </div>
              <div class="sidebar-rec-list">
                <div v-for="c in recommendCourses" :key="c.id" class="rec-card" @click="goToCourse(c.id)">
                  <div class="rec-card-cover" :style="c.coverUrl ? { backgroundImage: `url(${c.coverUrl})`, backgroundSize: 'cover', backgroundPosition: 'center' } : { background: recColors[recommendCourses.indexOf(c) % recColors.length] }">
                    <el-icon v-if="!c.coverUrl" size="32" color="#fff"><Collection /></el-icon>
                  </div>
                  <div class="rec-card-body">
                    <div class="rec-card-name" :title="c.courseName">{{ c.courseName }}</div>
                    <div class="rec-card-meta">
                      <span>{{ c.category || '暂无分类' }}</span>
                      <span class="rec-card-rating">⭐ {{ c.rating || 0 }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>
      </div>
    </div>

    <!-- 评分对话框 -->
    <el-dialog title="课程评分" v-model="rateDialogVisible" width="420px" destroy-on-close>
      <div class="rate-dialog-body">
        <p class="rate-dialog-course">{{ course?.courseName }}</p>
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

    <el-empty v-if="!course && !loading" description="课程加载失败" class="load-fail" />
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { courseAPI, chapterAPI, studentCourseAPI, courseRecommendAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { formatDate } from '@/utils/format'
import {
  ArrowLeft, User, StarFilled, UserFilled, Clock, VideoPlay, Plus, Edit,
  Document, List, InfoFilled, Grid, TrendCharts, Calendar,
  WarningFilled, Check, Star, Collection, FolderOpened
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const course = ref(null)
const recommendCourses = ref([])
const chapters = ref([])
const isEnrolled = ref(false)
const loading = ref(false)
const ratings = ref([])
const myRating = ref(null)
const rateDialogVisible = ref(false)
const rateForm = ref({ rating: 3, ratingContent: '' })
let isUnmounted = false

const recColors = ['#1890FF', '#FF6B9D', '#FAAD14', '#00B96B', '#722ED1', '#FF4D4F']

const difficultyText = (val) => {
  const map = { 1: '入门', 2: '初级', 3: '中级', 4: '高级' }
  return map[val] || '未知'
}

const heroBgStyle = computed(() => {
  if (course.value?.coverUrl) {
    return { backgroundImage: `linear-gradient(rgba(0,0,0,0.55), rgba(0,0,0,0.7)), url(${course.value.coverUrl})` }
  }
  return { background: 'linear-gradient(135deg, #1890FF 0%, #36CFC9 100%)' }
})

const checkIsCreator = () => {
  if (!course.value || !userStore.userInfo) return false
  if (userStore.isAdmin()) return true
  if (userStore.isTeacher()) {
    return course.value.teacherId === userStore.userInfo.userId || course.value.createBy === userStore.userInfo.userId
  }
  return false
}

const loadData = async () => {
  if (isUnmounted) return
  course.value = null
  recommendCourses.value = []
  chapters.value = []
  isEnrolled.value = false
  loading.value = true

  try {
    const [detailRes, recommendRes] = await Promise.all([
      courseAPI.detail(route.params.id),
      courseRecommendAPI.recommend({ studentId: userStore.userInfo?.userId || 4, limit: 4 }).catch(() => ({ data: [] }))
    ])

    if (isUnmounted) return

    course.value = detailRes.data

    const recList = Array.isArray(recommendRes.data) ? recommendRes.data : []
    recommendCourses.value = recList.filter(c => c && c.id !== course.value?.id)

    if (course.value?.id) {
      try {
        const chapterRes = await chapterAPI.tree(course.value.id)
        chapters.value = chapterRes.data || []
      } catch (e) {
        console.error('加载章节失败:', e)
      }
    }

    if (course.value?.id) {
      try {
        const ratingsRes = await studentCourseAPI.ratings({ courseId: course.value.id })
        ratings.value = ratingsRes.data || []
        if (userStore.isStudent() && userStore.userInfo?.userId) {
          myRating.value = ratings.value.find(r => r.studentId === userStore.userInfo.userId) || null
        }
      } catch (e) {
        console.error('加载评分记录失败:', e)
      }
    }

    if (userStore.isStudent() && userStore.userInfo?.userId && course.value?.id) {
      try {
        const enrollRes = await studentCourseAPI.list({ studentId: userStore.userInfo.userId })
        const list = enrollRes.data || []
        isEnrolled.value = list.some(item => item.courseId === course.value.id)
      } catch (e) {
        console.error('检查选课状态失败:', e)
      }
    }
  } catch (e) {
    console.error('加载课程详情失败:', e)
    if (!isUnmounted) {
      ElMessage.error('加载课程详情失败')
    }
  } finally {
    if (!isUnmounted) {
      loading.value = false
    }
  }
}

onMounted(loadData)

onBeforeUnmount(() => {
  isUnmounted = true
  loading.value = false
})

watch(() => route.params.id, (newId, oldId) => {
  if (newId && newId !== oldId) {
    loadData()
  }
})

const goToCourse = (id) => {
  if (id === course.value?.id) {
    ElMessage.info('当前已在该课程页面')
    return
  }
  router.push(`/course/${id}`)
}

const handleBack = () => {
  isUnmounted = true
  loading.value = false
  router.back()
}

const handlePublish = async () => {
  try {
    await ElMessageBox.confirm('确认发布该课程？发布后将对学生可见', '发布确认', { type: 'success' })
    await courseAPI.publish(course.value.id)
    ElMessage.success('发布成功')
    course.value.status = 1
    course.value.publishTime = new Date().toISOString().replace('T', ' ').substring(0, 19)
  } catch (e) {
    if (e !== 'cancel') console.error('发布课程失败:', e)
  }
}

const startLearning = () => {
  router.push(`/learn/${course.value.id}`)
}

const goToEdit = () => {
  router.push(`/course-edit/${course.value.id}`)
}

const handleEnroll = async () => {
  try {
    await studentCourseAPI.enroll({ studentId: userStore.userInfo.userId, courseId: course.value.id })
    ElMessage.success('选课成功')
    isEnrolled.value = true
  } catch (e) {
    console.error('选课失败:', e)
  }
}

const openRateDialog = () => {
  const existing = myRating.value
  rateForm.value = { rating: existing?.rating || 3, ratingContent: existing?.ratingContent || '' }
  rateDialogVisible.value = true
}

const submitRating = async () => {
  try {
    if (!rateForm.value.rating) { ElMessage.warning('请选择评分'); return }
    await studentCourseAPI.rate({
      studentId: userStore.userInfo.userId,
      courseId: course.value.id,
      rating: rateForm.value.rating,
      ratingContent: rateForm.value.ratingContent
    })
    ElMessage.success('评分成功')
    rateDialogVisible.value = false
    // 刷新评分列表
    const ratingsRes = await studentCourseAPI.ratings({ courseId: course.value.id })
    ratings.value = ratingsRes.data || []
    myRating.value = ratings.value.find(r => r.studentId === userStore.userInfo.userId) || null
    // 刷新课程详情以更新平均评分
    const detailRes = await courseAPI.detail(course.value.id)
    course.value = detailRes.data
  } catch (e) {
    console.error('评分失败:', e)
  }
}
</script>

<style scoped>
/* ===== 页面容器 ===== */
.course-detail-page {
  max-width: 1200px;
  margin: 0 auto;
}

.course-detail-wrap {
  animation: fadeInUp 0.5s ease-out;
}

/* ===== 顶部 Hero 区 ===== */
.course-hero {
  position: relative;
  border-radius: 0 0 16px 16px;
  background-size: cover;
  background-position: center;
  color: #fff;
  overflow: hidden;
  margin-bottom: 24px;
}

.course-hero-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.35), rgba(0,0,0,0.6));
}

.course-hero-content {
  position: relative;
  z-index: 1;
  padding: 28px 32px 32px;
}

.course-breadcrumb {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  margin-bottom: 20px;
  opacity: 0.85;
}

.back-link {
  cursor: pointer;
  transition: opacity 0.2s;
}

.back-link:hover {
  opacity: 0.7;
}

.breadcrumb-divider {
  opacity: 0.5;
}

.breadcrumb-current {
  opacity: 0.7;
}

.course-hero-main {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}

.course-hero-info {
  flex: 1;
  min-width: 0;
}

.course-tags-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.category-tag {
  background: rgba(255,255,255,0.15) !important;
  color: #fff !important;
  border-color: rgba(255,255,255,0.3) !important;
}

.difficulty-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 10px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

.difficulty-1 { background: rgba(0, 185, 107, 0.85); color: #fff; }
.difficulty-2 { background: rgba(24, 144, 255, 0.85); color: #fff; }
.difficulty-3 { background: rgba(250, 173, 20, 0.85); color: #fff; }
.difficulty-4 { background: rgba(255, 77, 79, 0.85); color: #fff; }

.course-title {
  font-size: 28px;
  font-weight: 700;
  margin: 0 0 14px 0;
  line-height: 1.3;
  text-shadow: 0 2px 4px rgba(0,0,0,0.2);
}

.course-hero-meta {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.hero-meta-item {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 14px;
  opacity: 0.9;
}

.course-hero-actions {
  display: flex;
  gap: 12px;
  flex-shrink: 0;
  padding-bottom: 4px;
}

.hero-btn {
  border-radius: 8px;
  font-weight: 500;
}

.hero-btn.primary {
  background: #fff;
  color: var(--color-primary);
  border: none;
  box-shadow: 0 4px 14px rgba(0,0,0,0.15);
}

.hero-btn.primary:hover {
  background: #f0f9ff;
  transform: translateY(-1px);
}

/* ===== 主体内容区 ===== */
.course-body {
  padding: 0 8px 32px;
}

.content-card {
  background: var(--color-bg-card);
  border-radius: 12px;
  box-shadow: var(--shadow-card);
  padding: 24px;
  margin-bottom: 20px;
  transition: box-shadow 0.3s ease;
}

.content-card:hover {
  box-shadow: var(--shadow-md);
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 17px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 16px;
}

.chapter-count {
  margin-left: auto;
  font-weight: 400;
}

.course-desc {
  color: var(--color-text-regular);
  line-height: 1.8;
  font-size: 14px;
  margin: 0;
}

/* 章节树 */
.chapter-tree-wrap {
  padding: 4px 8px;
}

.chapter-node {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 2px 0;
}

.chapter-icon {
  color: var(--color-primary);
  flex-shrink: 0;
}

.chapter-name {
  font-size: 14px;
  color: var(--color-text-regular);
}

/* ===== 侧边栏 ===== */
.sidebar-card {
  background: var(--color-bg-card);
  border-radius: 12px;
  box-shadow: var(--shadow-card);
  padding: 20px;
  margin-bottom: 20px;
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.info-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.info-item-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.info-item-value {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-primary);
  text-align: right;
}

/* 发布提示 */
.publish-tip {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px;
  background: #FFFBE6;
  border-radius: 8px;
}

.publish-tip-text {
  flex: 1;
}

.publish-tip-title {
  font-size: 14px;
  font-weight: 600;
  color: #D48806;
  margin-bottom: 2px;
}

.publish-tip-desc {
  font-size: 12px;
  color: #D48806;
  opacity: 0.85;
}

/* ===== 侧边栏推荐课程 ===== */
.sidebar-rec-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.rec-card {
  background: var(--color-bg-card);
  border-radius: 10px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
  transition: all 0.3s ease;
  cursor: pointer;
}

.rec-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
}

.rec-card-cover {
  height: 90px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rec-card-body {
  padding: 12px 14px 14px;
}

.rec-card-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rec-card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.rec-card-rating {
  color: #FAAD14;
}

/* ===== 学生评价 ===== */
.rating-count {
  margin-left: 6px;
  font-size: 13px;
  color: var(--color-text-secondary);
  font-weight: 400;
}

.rate-action-btn {
  margin-left: auto;
}

.rating-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.rating-item {
  padding: 16px;
  background: #f8f9fa;
  border-radius: 10px;
}

.rating-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.rating-user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rating-user-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.rating-meta {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rating-time {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.rating-content {
  margin: 0;
  font-size: 14px;
  color: var(--color-text-regular);
  line-height: 1.6;
}

/* 评分对话框 */
.rate-dialog-body {
  padding: 8px 4px;
}

.rate-dialog-course {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 16px 0;
  text-align: center;
}

/* ===== 加载失败 ===== */
.load-fail {
  padding: 80px 0;
}

/* ===== 动画 ===== */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(16px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-in {
  animation: fadeInUp 0.5s ease-out;
}

/* ===== 响应式 ===== */
@media (max-width: 992px) {
  .course-hero-main {
    flex-direction: column;
    align-items: flex-start;
  }

  .course-hero-actions {
    width: 100%;
  }

  .hero-btn {
    flex: 1;
    justify-content: center;
  }

  .course-title {
    font-size: 22px;
  }
}

@media (max-width: 768px) {
  .course-hero-content {
    padding: 20px 20px 24px;
  }

  .course-body {
    padding: 0 4px 24px;
  }

  .content-card {
    padding: 16px;
  }
}
</style>
