<template>
  <div class="learn-page">
    <!-- 课程标题栏 -->
    <div class="course-header">
      <div class="header-left">
        <el-button
          type="primary"
          text
          :icon="ArrowLeft"
          @click="goBack"
        >
          返回
        </el-button>
        <el-divider direction="vertical" />
        <span class="course-title">{{ courseInfo.courseName || '课程学习' }}</span>
      </div>
      <div class="header-right">
        <span class="progress-text">学习进度 {{ progressPercent }}%</span>
        <el-progress
          :percentage="progressPercent"
          :stroke-width="8"
          style="width: 160px"
        />
      </div>
    </div>

    <!-- 主体区域 -->
    <div class="learn-body">
      <!-- 左侧章节大纲 -->
      <aside class="chapter-sidebar">
        <div class="sidebar-header">
          <el-icon><Collection /></el-icon>
          <span>课程目录</span>
        </div>
        <div class="chapter-tree">
          <div
            v-for="chapter in chapterTree"
            :key="chapter.id"
            class="tree-chapter"
          >
            <!-- 章级别节点 -->
            <div
              class="tree-node chapter-node"
              :class="{ expanded: chapter.expanded }"
              @click="toggleChapter(chapter)"
            >
              <el-icon class="expand-icon">
                <ArrowRight v-if="!chapter.expanded" />
                <ArrowRight v-else style="transform: rotate(90deg)" />
              </el-icon>
              <span class="node-title">{{ chapter.chapterName }}</span>
              <el-icon
                v-if="isChapterCompleted(chapter)"
                class="check-icon"
              >
                <CircleCheck />
              </el-icon>
            </div>

            <!-- 节级别节点 -->
            <div
              v-show="chapter.expanded"
              class="chapter-children"
            >
              <div
                v-for="section in chapter.children"
                :key="section.id"
                class="tree-node section-node"
                :class="{ active: currentChapterId === Number(section.id) }"
                @click.stop="selectChapter(section)"
              >
                <el-icon class="type-icon">
                  <VideoPlay v-if="section.chapterType === 1" />
                  <Document v-else-if="section.chapterType === 2" />
                  <el-icon v-else><Document /></el-icon>
                </el-icon>
                <span class="node-title">{{ section.chapterName }}</span>
                <el-icon
                  v-if="completedChapters.has(Number(section.id))"
                  class="check-icon completed"
                >
                  <CircleCheck />
                </el-icon>
              </div>
            </div>
          </div>
        </div>
      </aside>

      <!-- 右侧内容区域 -->
      <main class="content-area">
        <div v-if="currentChapter" class="content-card">
          <!-- 章节标题 -->
          <h2 class="chapter-title">{{ currentChapter.chapterName }}</h2>

          <!-- 根据类型渲染不同内容 -->
          <div class="chapter-content">
            <!-- 视频类型 -->
            <div v-if="currentChapter.chapterType === 1" class="video-content">
              <video
                v-if="currentChapter.videoUrl"
                :src="currentChapter.videoUrl"
                controls
                class="video-player"
              ></video>
              <div v-else class="video-placeholder">
                <div class="video-box empty-box">
                  <el-icon class="play-icon"><VideoPlay /></el-icon>
                  <p class="placeholder-text">暂无视频</p>
                  <p class="placeholder-desc">该章节暂未上传视频</p>
                </div>
              </div>
            </div>

            <!-- 文档类型 -->
            <div v-else-if="currentChapter.chapterType === 2" class="doc-content">
              <div v-if="currentChapter.content" class="doc-html" v-html="currentChapter.content"></div>
              <div v-else class="doc-placeholder">
                <div class="doc-box empty-box">
                  <el-icon class="doc-icon"><Document /></el-icon>
                  <p class="placeholder-text">暂无文档内容</p>
                  <p class="placeholder-desc">该章节暂未添加文档内容</p>
                </div>
              </div>
            </div>

            <!-- 测验类型 / 随堂测验区域 -->
            <div v-else-if="currentChapter.chapterType === 3 || chapterQuiz" class="quiz-section">
              <div v-if="chapterQuiz && !quizSubmitted" class="quiz-active">
                <div class="quiz-header-bar">
                  <el-icon :size="20" color="#e6a23c"><EditPen /></el-icon>
                  <span class="quiz-header-title">随堂测验：{{ chapterQuiz.examName }}</span>
                  <el-tag size="small" type="info">{{ chapterQuiz.totalScore }}分</el-tag>
                </div>
                <p class="quiz-desc">完成本节学习后，请认真作答以下题目</p>
                <div v-for="(q, i) in chapterQuiz.parsedQuestions" :key="i" class="quiz-q-item">
                  <div class="quiz-q-header">
                    <span class="quiz-q-index">{{ i + 1 }}.</span>
                    <span class="quiz-q-text">{{ q.questionText || q.question }}</span>
                    <span class="quiz-q-score">（{{ q.score || 5 }}分）</span>
                  </div>
                  <div v-if="q.options && Array.isArray(q.options)" class="quiz-q-options">
                    <el-radio-group v-model="quizAnswers[i]" class="quiz-radio-group">
                      <el-radio v-for="(opt, j) in q.options" :key="j" :value="String.fromCharCode(65 + j)" class="quiz-radio-item">
                        {{ String.fromCharCode(65 + j) }}. {{ opt }}
                      </el-radio>
                    </el-radio-group>
                  </div>
                  <el-input v-else v-model="quizAnswers[i]" placeholder="请输入答案" style="max-width:400px" />
                </div>
                <el-button type="primary" size="large" @click="submitChapterQuiz" :loading="quizSubmitting" style="margin-top:20px">
                  提交测验
                </el-button>
              </div>

              <!-- 测验结果 -->
              <div v-else-if="chapterQuiz && quizSubmitted" class="quiz-result">
                <el-result :icon="quizPassed ? 'success' : 'warning'" :title="quizPassed ? '测验通过！' : '继续加油！'" :sub-title="`得分：${quizScore}/${chapterQuiz.totalScore}`"></el-result>
                <el-button type="primary" @click="quizSubmitted = false; quizAnswers = []; quizScore = 0; quizPassed = false" style="margin-top:12px">重新作答</el-button>
                <div v-for="(q, i) in chapterQuiz.parsedQuestions" :key="i" class="quiz-q-item" :class="quizResultDetails[i]?.correct ? 'quiz-correct' : 'quiz-wrong'">
                  <div class="quiz-q-header">
                    <span class="quiz-q-index">{{ i + 1 }}.</span>
                    <span class="quiz-q-text">{{ q.questionText || q.question }}</span>
                    <el-tag :type="quizResultDetails[i]?.correct ? 'success' : 'danger'" size="small">{{ quizResultDetails[i]?.correct ? '正确' : '错误' }}</el-tag>
                  </div>
                  <div v-if="q.options && Array.isArray(q.options)" class="quiz-q-options-result">
                    <p v-for="(opt, j) in q.options" :key="j" :class="getQuizOptClass(i, String.fromCharCode(65 + j), q.answer)">
                      {{ String.fromCharCode(65 + j) }}. {{ opt }}
                      <span v-if="String.fromCharCode(65 + j).toUpperCase() === (q.answer || '').toString().trim().toUpperCase() && String.fromCharCode(65 + j).toUpperCase() === (quizAnswers[i] || '').toString().trim().toUpperCase()" class="qz-mark-correct">（你的答案 ✓）</span>
                      <span v-else-if="String.fromCharCode(65 + j).toUpperCase() === (q.answer || '').toString().trim().toUpperCase()" class="qz-mark-correct">（正确答案）</span>
                      <span v-else-if="String.fromCharCode(65 + j).toUpperCase() === (quizAnswers[i] || '').toString().trim().toUpperCase()" class="qz-mark-wrong">（你的答案 ✗）</span>
                    </p>
                  </div>
                  <div v-else class="quiz-text-answer">
                    <p>你的答案：{{ quizAnswers[i] || '未作答' }}</p>
                    <p>参考答案：{{ q.answer || '暂无' }}</p>
                  </div>
                </div>
              </div>

              <!-- 没有关联测验 -->
              <div v-else class="quiz-placeholder">
                <div class="quiz-box">
                  <el-icon class="quiz-icon"><Document /></el-icon>
                  <p class="placeholder-text">章节测验</p>
                  <p class="placeholder-desc">完成本章节学习后，请参加测验检验学习成果</p>
                  <el-button type="primary" size="large" @click="startQuiz">点击开始测验</el-button>
                </div>
              </div>
            </div>

            <!-- 未知类型 -->
            <div v-else class="unknown-placeholder">
              <p>未知的内容类型</p>
            </div>
          </div>

          <!-- 底部导航按钮 -->
          <div class="content-footer">
            <el-button
              :disabled="!hasPrevChapter"
              :icon="ArrowLeft"
              @click="goToPrevChapter"
            >
              上一章
            </el-button>
            <el-button
              v-if="isLastChapter && progressPercent < 100"
              type="success"
              :loading="finishLoading"
              @click="finishCourse"
            >
              <el-icon class="el-icon--left"><CircleCheck /></el-icon>
              完成课程
            </el-button>
            <el-button
              v-else
              :disabled="!hasNextChapter"
              type="primary"
              @click="goToNextChapter"
            >
              下一章
              <el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
          </div>
        </div>

        <!-- 无内容状态 -->
        <div v-else class="empty-state">
          <el-empty description="请选择章节开始学习" />
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { chapterAPI, courseAPI, studentCourseAPI, examAPI, examRecordAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import {
  VideoPlay, Document, CircleCheck, ArrowLeft, ArrowRight, Collection, EditPen
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 路由参数
const courseId = computed(() => Number(route.params.courseId))
const routeChapterId = computed(() => route.params.chapterId ? Number(route.params.chapterId) : null)

// 数据
const courseInfo = ref({})
const chapterTree = ref([])
const currentChapterId = ref(null)
const completedChapters = ref(new Set())
const flatChapters = ref([])
const studentCourse = ref(null)
const finishLoading = ref(false)

// 随堂测验状态
const chapterQuiz = ref(null)
const quizAnswers = ref([])
const quizSubmitted = ref(false)
const quizScore = ref(0)
const quizPassed = ref(false)
const quizSubmitting = ref(false)
const quizResultDetails = ref([])

// 当前章节（兼容旧数据：从 content 解析 videoUrl）
const currentChapter = computed(() => {
  if (!currentChapterId.value) return null
  const ch = flatChapters.value.find(ch => Number(ch.id) === currentChapterId.value) || null
  if (ch && ch.chapterType === 1 && !ch.videoUrl && ch.content) {
    const match = ch.content.match(/src="([^"]+)"/)
    if (match) ch.videoUrl = match[1]
  }
  return ch
})

// 计算进度百分比（优先使用后端存储的值，保持一致性）
const progressPercent = computed(() => {
  if (flatChapters.value.length === 0) return 0
  const completed = flatChapters.value.filter(ch => completedChapters.value.has(Number(ch.id))).length
  // 如果所有章节都已完成，直接返回100%（兜底，避免后端数据不一致）
  if (completed === flatChapters.value.length) {
    return 100
  }
  // 如果后端有存储进度，优先使用（与"我的课程"页面保持一致）
  if (studentCourse.value?.progress != null) {
    return Math.round(Number(studentCourse.value.progress))
  }
  return Math.round((completed / flatChapters.value.length) * 100)
})

// 标记单个章节为已完成
function markCompleted(chapterId) {
  const id = Number(chapterId)
  if (!id || completedChapters.value.has(id)) return false
  const newSet = new Set(completedChapters.value)
  newSet.add(id)
  completedChapters.value = newSet
  return true
}

// 当前章节在扁平列表中的索引
const currentIndex = computed(() => {
  return flatChapters.value.findIndex(ch => Number(ch.id) === currentChapterId.value)
})

// 是否有上一章
const hasPrevChapter = computed(() => {
  return currentIndex.value > 0
})

// 是否有下一章
const hasNextChapter = computed(() => {
  return currentIndex.value >= 0 && currentIndex.value < flatChapters.value.length - 1
})

// 是否在最后一章
const isLastChapter = computed(() => {
  return currentIndex.value >= 0 && currentIndex.value === flatChapters.value.length - 1
})

// 检查章（父节点）下所有节是否都已完成
function isChapterCompleted(chapter) {
  if (!chapter.children || chapter.children.length === 0) return false
  return chapter.children.every(child => completedChapters.value.has(Number(child.id)))
}

// 展开/折叠章
function toggleChapter(chapter) {
  chapter.expanded = !chapter.expanded
}

// 选择章节
function selectChapter(chapter) {
  const chapterIdNum = Number(chapter.id)
  currentChapterId.value = chapterIdNum
  // 更新路由
  router.replace({
    name: 'Learn',
    params: {
      courseId: courseId.value,
      chapterId: chapterIdNum
    }
  })
  // 如果进入最后一个章节，自动标记为已完成（避免无法到达100%）
  const idx = flatChapters.value.findIndex(ch => Number(ch.id) === Number(chapter.id))
  if (idx === flatChapters.value.length - 1 && flatChapters.value.length > 0) {
    markCompleted(chapter.id)
    syncProgress()
  }
}

// 上一章
function goToPrevChapter() {
  if (!hasPrevChapter.value) return
  const prev = flatChapters.value[currentIndex.value - 1]
  selectChapter(prev)
}

// 下一章
function goToNextChapter() {
  if (!hasNextChapter.value) return
  // 将当前章节标记为已完成
  const current = flatChapters.value[currentIndex.value]
  if (current) {
    markCompleted(current.id)
    syncProgress()
  }
  const next = flatChapters.value[currentIndex.value + 1]
  selectChapter(next)
}

// 完成课程（最后一章点击）
async function finishCourse() {
  if (flatChapters.value.length === 0) return
  finishLoading.value = true
  try {
    // 将所有章节标记为已完成
    const newSet = new Set(completedChapters.value)
    flatChapters.value.forEach(ch => {
      if (ch.id != null) {
        newSet.add(Number(ch.id))
      }
    })
    completedChapters.value = newSet
    // 同步进度到后端
    await syncProgress()
    ElMessage.success('恭喜！您已完成本课程的全部学习')
  } catch (e) {
    ElMessage.error('完成课程失败，请稍后重试')
  } finally {
    finishLoading.value = false
  }
}

// 返回上一页
function goBack() {
  router.back()
}

// 开始测验
function startQuiz() {
  if (!currentChapter.value) return
  router.push({
    name: 'ExamTake',
    params: {
      examId: currentChapter.value.id
    }
  })
}

// 加载章节关联的随堂测验
async function loadChapterQuiz() {
  chapterQuiz.value = null
  quizSubmitted.value = false
  quizAnswers.value = []
  quizScore.value = 0
  quizPassed.value = false
  quizResultDetails.value = []
  if (!currentChapter.value) return

  // 从章节 content/quizJson 加载测验题目
  const ch = currentChapter.value
  let quizJson = null
  if (ch.quizJson) quizJson = ch.quizJson
  else if (ch.content && (ch.chapterType === 3)) quizJson = ch.content

  let examId = null
  if (!quizJson) {
    // 回退：通过 exam API 加载
    try {
      const res = await examAPI.byChapter(ch.id)
      if (res.data && res.data.id) {
        quizJson = res.data.questionsJson
        examId = res.data.id
      }
    } catch (e) { /* ignore */ }
  }

  if (quizJson) {
    try {
      const questions = JSON.parse(quizJson)
      if (Array.isArray(questions) && questions.length > 0) {
        chapterQuiz.value = {
          examName: ch.chapterName,
          totalScore: questions.reduce((sum, q) => sum + (q.score || 5), 0),
          parsedQuestions: questions
        }
        quizAnswers.value = new Array(questions.length).fill(null)

        // 查找已有提交记录（用于从 exam/by-chapter 回退）
        if (!examId) {
          try {
            const res = await examAPI.byChapter(ch.id)
            if (res.data && res.data.id) {
              examId = res.data.id
            }
          } catch (e) { /* ignore */ }
        }
        if (examId) {
          chapterQuiz.value._examId = examId
        }

        // 检查学生是否已提交过该测验
        if (examId && userStore.isStudent()) {
          try {
            const recordsRes = await examRecordAPI.records({ examId, studentId: userStore.userInfo?.userId })
            const records = recordsRes.data || []
            if (records.length > 0) {
              const record = records[0]
              // 已提交，恢复历史结果
              quizSubmitted.value = true
              quizScore.value = (record.score || 0) + (record.subjectiveScore || 0)
              quizPassed.value = record.isPassed === 1
              // 尝试恢复答案
              if (record.answersJson) {
                try {
                  const answersMap = JSON.parse(record.answersJson)
                  questions.forEach((q, i) => {
                    const qId = q.id || (i + 1)
                    if (answersMap[qId] != null) {
                      quizAnswers.value[i] = answersMap[qId]
                    }
                  })
                } catch (e) { /* ignore */ }
              }
              // 恢复答题详情
              quizResultDetails.value = questions.map((q, i) => {
                const studentAns = (quizAnswers.value[i] || '').toString().trim().toUpperCase()
                const correctAns = (q.answer || '').toString().trim().toUpperCase()
                return { correct: studentAns === correctAns }
              })
            }
          } catch (e) { console.error('检查测验提交记录失败:', e) }
        }
      }
    } catch (e) { console.error('解析测验题目失败:', e) }
  }
}

// 提交随堂测验
async function submitChapterQuiz() {
  const questions = chapterQuiz.value.parsedQuestions
  const unanswered = quizAnswers.value.filter(v => v == null || v === '').length
  if (unanswered > 0) { ElMessage.warning(`还有 ${unanswered} 道题未作答`); return }
  quizSubmitting.value = true
  let correctCount = 0
  const details = questions.map((q, i) => {
    const studentAns = (quizAnswers.value[i] || '').toString().trim().toUpperCase()
    const correctAns = (q.answer || '').toString().trim().toUpperCase()
    const correct = studentAns === correctAns
    if (correct) correctCount++
    return { correct }
  })
  quizResultDetails.value = details
  quizScore.value = correctCount * (questions[0]?.score || 5)
  quizPassed.value = correctCount >= Math.ceil(questions.length * 0.6)
  quizSubmitted.value = true

  // 测验完成后，将该章节标记为已完成并同步学习进度
  if (currentChapter.value) {
    markCompleted(currentChapter.value.id)
    syncProgress()
  }

  // 同步到后端（通过 exam record）
  try {
    let examId = chapterQuiz.value._examId
    // 如果没有 examId，尝试通过章节获取
    if (!examId && currentChapter.value) {
      try {
        const examRes = await examAPI.byChapter(currentChapter.value.id)
        if (examRes.data && examRes.data.id) {
          examId = examRes.data.id
          chapterQuiz.value._examId = examId
        }
      } catch (e) { /* ignore */ }
    }
    if (examId) {
      const answersMap = {}
      questions.forEach((q, i) => {
        const qId = q.id || (i + 1)
        if (quizAnswers.value[i] != null && quizAnswers.value[i] !== '') {
          answersMap[qId] = quizAnswers.value[i]
        }
      })
      await examRecordAPI.submit({
        examId,
        studentId: userStore.userInfo?.userId,
        answersJson: JSON.stringify(answersMap),
        score: quizScore.value
      })
    }
  } catch (e) { console.error('同步测验成绩失败:', e) }
  quizSubmitting.value = false
}

// 获取选项样式
function getQuizOptClass(qIdx, optLetter, correctAnswer) {
  const myAnswer = (quizAnswers.value[qIdx] || '').toString().trim().toUpperCase()
  const correctAns = (correctAnswer || '').toString().trim().toUpperCase()
  const opt = optLetter.toUpperCase()
  if (opt === correctAns && opt === myAnswer) return 'qz-opt-correct'
  if (opt === correctAns) return 'qz-opt-correct'
  if (opt === myAnswer) return 'qz-opt-wrong'
  return ''
}

// 构建扁平章节列表（仅包含节级别的节点）
function buildFlatChapters(tree) {
  const flat = []
  tree.forEach(chapter => {
    if (chapter.children && chapter.children.length > 0) {
      chapter.children.forEach(section => {
        // 确保 id 为数值类型，避免后端 Long 序列化为字符串导致比较失败
        if (section.id != null) {
          section.id = Number(section.id)
        }
        flat.push(section)
      })
    }
  })
  return flat
}

// 初始化展开状态并确保有 expanded 属性
function initTreeState(tree) {
  tree.forEach(chapter => {
    if (typeof chapter.expanded !== 'boolean') {
      chapter.expanded = true
    }
  })
}

// 根据已完成章节数初始化 completedChapters Set
function initCompletedChapters(completedCount) {
  const newSet = new Set()
  const count = Math.min(completedCount || 0, flatChapters.value.length)
  for (let i = 0; i < count; i++) {
    if (flatChapters.value[i]) {
      newSet.add(Number(flatChapters.value[i].id))
    }
  }
  completedChapters.value = newSet
}

// 更新学习进度到后端
async function syncProgress() {
  const studentId = userStore.userInfo?.userId
  if (!studentId || !courseId.value) return
  const completed = completedChapters.value.size
  const total = flatChapters.value.length
  if (total === 0) return
  try {
    await studentCourseAPI.updateProgress({
      studentId,
      courseId: courseId.value,
      completedChapters: completed,
      totalChapters: total
    })
    // 更新本地 studentCourse 以同步进度显示
    if (!studentCourse.value) {
      studentCourse.value = {}
    }
    studentCourse.value.completedChapters = completed
    studentCourse.value.progress = Math.round((completed / total) * 100)
  } catch (error) {
    console.error('同步学习进度失败:', error)
  }
}

// 加载数据
async function loadData() {
  try {
    // 加载课程详情
    const courseRes = await courseAPI.detail(courseId.value)
    if (courseRes.data) {
      courseInfo.value = courseRes.data
    }

    // 加载章节树
    const chapterRes = await chapterAPI.tree(courseId.value)
    if (chapterRes.data) {
      chapterTree.value = chapterRes.data
      initTreeState(chapterTree.value)
      flatChapters.value = buildFlatChapters(chapterTree.value)

      // 加载学生选课记录（进度）
      const studentId = userStore.userInfo?.userId
      if (studentId) {
        try {
          const scRes = await studentCourseAPI.list({ studentId })
          const list = scRes.data || []
          studentCourse.value = list.find(sc => Number(sc.courseId) === courseId.value) || null
          // 根据后端记录的已完成章节数初始化
          initCompletedChapters(studentCourse.value?.completedChapters)
        } catch (e) {
          console.error('加载选课记录失败:', e)
        }
      }

      // 如果有路由传入的 chapterId，则选中该章节
      if (routeChapterId.value) {
        const found = flatChapters.value.find(ch => Number(ch.id) === routeChapterId.value)
        if (found) {
          currentChapterId.value = routeChapterId.value
        } else if (flatChapters.value.length > 0) {
          currentChapterId.value = Number(flatChapters.value[0].id)
        }
      } else if (flatChapters.value.length > 0) {
        // 默认选中第一章
        currentChapterId.value = Number(flatChapters.value[0].id)
      }

      // 如果后端进度与前端计算的不一致，主动同步（修复历史数据不一致问题）
      const computedCompleted = completedChapters.value.size
      const computedProgress = Math.round((computedCompleted / flatChapters.value.length) * 100)
      const backendProgress = studentCourse.value?.progress != null
        ? Math.round(Number(studentCourse.value.progress))
        : null
      if (backendProgress !== computedProgress && flatChapters.value.length > 0) {
        syncProgress()
      }
    }
  } catch (error) {
    console.error('加载学习数据失败:', error)
    ElMessage.error('加载课程数据失败，请稍后重试')
  }
}

onMounted(() => {
  loadData()
})

// 切换章节时加载随堂测验
watch(currentChapterId, () => {
  if (currentChapterId.value) loadChapterQuiz()
})
</script>

<style scoped>
.learn-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - var(--header-height, 60px));
  background-color: var(--bg-color-page, #f5f7fa);
}

/* 课程标题栏 */
.course-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 24px;
  background-color: #fff;
  border-bottom: 1px solid var(--border-color-light, #e4e7ed);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.course-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-color-primary, #303133);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.progress-text {
  font-size: 14px;
  color: var(--text-color-regular, #606266);
}

/* 主体区域 */
.learn-body {
  display: flex;
  flex: 1;
  overflow: hidden;
}

/* 左侧章节大纲 */
.chapter-sidebar {
  width: 260px;
  flex-shrink: 0;
  background-color: #fff;
  border-right: 1px solid var(--border-color-light, #e4e7ed);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.sidebar-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 20px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-color-primary, #303133);
  border-bottom: 1px solid var(--border-color-light, #e4e7ed);
}

.chapter-tree {
  flex: 1;
  overflow-y: auto;
  padding: 8px 0;
}

.tree-chapter {
  margin-bottom: 4px;
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  cursor: pointer;
  transition: background-color 0.2s;
  user-select: none;
}

.tree-node:hover {
  background-color: var(--fill-color-light, #f5f7fa);
}

.chapter-node {
  font-weight: 600;
  color: var(--text-color-primary, #303133);
  padding-left: 12px;
}

.expand-icon {
  font-size: 12px;
  color: var(--text-color-secondary, #909399);
  transition: transform 0.2s;
}

.section-node {
  padding-left: 36px;
  font-size: 14px;
  color: var(--text-color-regular, #606266);
}

.section-node.active {
  background-color: var(--primary-color-light, #ecf5ff);
  color: var(--primary-color, #409eff);
  font-weight: 600;
}

.type-icon {
  font-size: 14px;
  color: var(--text-color-secondary, #909399);
}

.section-node.active .type-icon {
  color: var(--primary-color, #409eff);
}

.node-title {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.check-icon {
  font-size: 14px;
  color: var(--text-color-placeholder, #c0c4cc);
}

.check-icon.completed {
  color: var(--success-color, #67c23a);
}

.chapter-node .check-icon {
  color: var(--success-color, #67c23a);
}

.chapter-children {
  overflow: hidden;
}

/* 右侧内容区域 */
.content-area {
  flex: 1;
  padding: 20px 24px;
  overflow-y: auto;
}

.content-card {
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  padding: 24px;
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.chapter-title {
  margin: 0 0 20px 0;
  font-size: 22px;
  font-weight: 600;
  color: var(--text-color-primary, #303133);
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border-color-light, #e4e7ed);
}

.chapter-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

/* 视频内容 */
.video-content {
  display: flex;
  justify-content: center;
  align-items: center;
  flex: 1;
}

.video-player {
  width: 100%;
  max-width: 960px;
  aspect-ratio: 16 / 9;
  border-radius: 8px;
  background-color: #000;
}

/* 视频占位 */
.video-placeholder {
  display: flex;
  justify-content: center;
  align-items: center;
  flex: 1;
  width: 100%;
}

.video-box {
  width: 100%;
  max-width: 800px;
  aspect-ratio: 16 / 9;
  background-color: var(--primary-color, #409eff);
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #fff;
}

.video-box.empty-box {
  background-color: var(--fill-color-light, #f5f7fa);
  color: var(--text-color-regular, #606266);
  border: 1px dashed var(--border-color, #dcdfe6);
}

.empty-box .play-icon,
.empty-box .doc-icon {
  color: var(--text-color-placeholder, #c0c4cc);
}

.play-icon {
  font-size: 64px;
  margin-bottom: 12px;
}

.placeholder-text {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 8px 0;
}

.placeholder-desc {
  font-size: 14px;
  opacity: 0.8;
  margin: 0;
}

/* 文档内容 */
.doc-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.doc-html {
  width: 100%;
  max-width: 800px;
  margin: 0 auto;
  padding: 24px 32px;
  background-color: #fff;
  border: 1px solid var(--border-color-light, #e4e7ed);
  border-radius: 8px;
  line-height: 1.8;
  color: var(--text-color-primary, #303133);
}

.doc-html :deep(h1),
.doc-html :deep(h2),
.doc-html :deep(h3) {
  margin-top: 24px;
  margin-bottom: 16px;
  font-weight: 600;
  color: var(--text-color-primary, #303133);
}

.doc-html :deep(p) {
  margin-bottom: 12px;
}

.doc-html :deep(img) {
  max-width: 100%;
  border-radius: 4px;
  margin: 12px 0;
}

.doc-html :deep(pre) {
  background-color: var(--fill-color-light, #f5f7fa);
  padding: 16px;
  border-radius: 4px;
  overflow-x: auto;
  margin: 12px 0;
}

.doc-html :deep(code) {
  font-family: 'Courier New', Consolas, monospace;
  font-size: 14px;
}

.doc-html :deep(ul),
.doc-html :deep(ol) {
  margin-bottom: 12px;
  padding-left: 24px;
}

.doc-html :deep(li) {
  margin-bottom: 4px;
}

/* 文档占位 */
.doc-placeholder {
  display: flex;
  justify-content: center;
  align-items: flex-start;
  flex: 1;
  width: 100%;
}

.doc-box {
  width: 100%;
  max-width: 800px;
  background-color: #fff;
  border: 1px solid var(--border-color-light, #e4e7ed);
  border-radius: 8px;
  padding: 40px;
  text-align: center;
}

.doc-box.empty-box {
  background-color: var(--fill-color-light, #f5f7fa);
  border-style: dashed;
}

.doc-icon {
  font-size: 48px;
  color: var(--primary-color, #409eff);
  margin-bottom: 12px;
}

/* 测验占位 */
.quiz-placeholder {
  display: flex;
  justify-content: center;
  align-items: center;
  flex: 1;
}

.quiz-box {
  width: 100%;
  max-width: 500px;
  background-color: #fff;
  border: 2px dashed var(--border-color, #dcdfe6);
  border-radius: 8px;
  padding: 48px 32px;
  text-align: center;
}

.quiz-icon {
  font-size: 48px;
  color: var(--warning-color, #e6a23c);
  margin-bottom: 12px;
}

/* ===== 随堂测验答题区 ===== */
.quiz-section { flex: 1; }
.quiz-active, .quiz-result { padding: 16px 0; }
.quiz-header-bar {
  display: flex; align-items: center; gap: 10px;
  padding: 12px 16px; margin-bottom: 12px;
  background: #fef7e4; border-radius: 8px; border-left: 4px solid #e6a23c;
}
.quiz-header-title { font-size: 16px; font-weight: 600; color: #303133; }
.quiz-desc { font-size: 13px; color: #909399; margin: 0 0 16px; }
.quiz-q-item {
  padding: 14px 18px; margin-bottom: 10px;
  border: 1px solid #e6e6e6; border-radius: 8px; background: #fff;
}
.quiz-q-header { display: flex; align-items: flex-start; gap: 6px; margin-bottom: 10px; font-weight: 600; }
.quiz-q-index { color: #909399; flex-shrink: 0; }
.quiz-q-text { flex: 1; word-break: break-word; }
.quiz-q-score { font-size: 12px; color: #909399; font-weight: normal; flex-shrink: 0; }
.quiz-q-options { margin-left: 20px; }
.quiz-radio-group { display: flex; flex-direction: column; gap: 6px; align-items: flex-start; }
.quiz-radio-item { margin-right: 0 !important; padding: 4px 8px; border-radius: 6px; width: 100%; }
.quiz-radio-item:hover { background: #ecf5ff; }
.quiz-q-options-result p { padding: 6px 12px; margin: 3px 0; border-radius: 6px; }
.qz-opt-correct { background: #f0f9eb; color: #67c23a; font-weight: 600; }
.qz-opt-wrong { background: #fef0f0; color: #f56c6c; text-decoration: line-through; }
.qz-mark-correct { color: #67c23a; font-size: 12px; margin-left: 8px; }
.qz-mark-wrong { color: #f56c6c; font-size: 12px; margin-left: 8px; }
.quiz-correct { border-color: #67c23a; background: #f0f9eb; }
.quiz-wrong { border-color: #f56c6c; background: #fef0f0; }
.quiz-text-answer { margin: 8px 0 8px 20px; font-size: 14px; color: #606266; }
.quiz-text-answer p { margin: 4px 0; }

/* 底部导航 */
.content-footer {
  display: flex;
  justify-content: space-between;
  padding-top: 20px;
  margin-top: 20px;
  border-top: 1px solid var(--border-color-light, #e4e7ed);
}

/* 空状态 */
.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
}
</style>
