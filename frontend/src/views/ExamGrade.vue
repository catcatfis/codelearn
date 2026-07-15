<template>
  <div class="page-container">
    <!-- 页面标题 -->
    <div class="page-title">
      <el-icon :size="24"><EditPen /></el-icon>
      <span>批改试卷</span>
      <span v-if="exam" class="page-title-count">{{ exam.examName }}</span>
    </div>

    <!-- 考试信息概览 -->
    <div v-if="exam" class="section-card info-bar animate-fade-in">
      <div class="info-item">
        <el-icon :size="16"><Trophy /></el-icon>
        <span class="info-label">总分</span>
        <span class="info-value">{{ exam.totalScore }}分</span>
      </div>
      <el-divider direction="vertical" />
      <div class="info-item">
        <el-icon :size="16"><CircleCheck /></el-icon>
        <span class="info-label">及格线</span>
        <span class="info-value">{{ exam.passScore }}分</span>
      </div>
      <el-divider direction="vertical" />
      <div class="info-item">
        <el-icon :size="16"><Document /></el-icon>
        <span class="info-label">主观题</span>
        <span class="info-value">{{ subjectiveQuestionCount }} 道（共 {{ subjectiveTotalScore }} 分）</span>
      </div>
      <el-divider direction="vertical" />
      <div class="info-item">
        <el-icon :size="16"><User /></el-icon>
        <span class="info-label">待批改</span>
        <span class="info-value">{{ records.length }} 份</span>
      </div>
      <div class="info-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <!-- 无主观题提示 -->
    <div v-if="exam && subjectiveQuestionCount === 0" class="section-card animate-fade-in">
      <el-empty description="该考试不含主观题，无需人工批改">
        <template #image>
          <el-icon :size="60" color="#ccc"><CircleCheck /></el-icon>
        </template>
        <el-button @click="$router.back()">返回考试列表</el-button>
      </el-empty>
    </div>

    <!-- 待批改列表 -->
    <div v-else class="section-card animate-fade-in" style="animation-delay: 0.1s">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">待批改试卷</span>
        </div>
      </div>

      <el-table :data="records" empty-text="暂无待批改的试卷" v-loading="loading">
        <el-table-column label="学生" min-width="120">
          <template #default="{ row }">
            <div class="student-cell">
              <el-icon :size="16"><User /></el-icon>
              <span>{{ row.studentName || `学生${row.studentId}` }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="客观题得分" width="120" align="center">
          <template #default="{ row }">
            <span class="score-objective">{{ row.score || 0 }}分</span>
          </template>
        </el-table-column>

        <el-table-column label="主观题得分" width="120" align="center">
          <template #default="{ row }">
            <span class="score-subjective">{{ getSubjectiveTotal(row) }}分</span>
            <span class="score-unit">/ {{ subjectiveTotalScore }}分</span>
          </template>
        </el-table-column>

        <el-table-column label="总分预估" width="100" align="center">
          <template #default="{ row }">
            <span class="score-total">{{ (row.score || 0) + getSubjectiveTotal(row) }}分</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button
              v-if="!isGraded(row)"
              type="primary"
              size="small"
              :loading="isGrading(row)"
              @click="submitGrade(row)"
            >提交</el-button>
            <el-tag v-else type="success" size="small" effect="dark">已批改</el-tag>
          </template>
        </el-table-column>

        <!-- 展开行：查看答案详情 -->
        <el-table-column type="expand" width="50">
          <template #default="{ row }">
            <div class="answer-detail">
              <div class="answer-detail-title">
                <el-icon :size="16"><Document /></el-icon>
                <span>答题详情</span>
              </div>
              <div v-for="(q, idx) in questions" :key="idx" class="answer-item" :class="{ 'answer-item-subjective': !isObjective(q.type) }">
                <div class="answer-question">
                  <el-tag size="small" :type="getQuestionTypeTag(q.type)">{{ getQuestionTypeName(q.type) }}</el-tag>
                  <span class="question-index">{{ idx + 1 }}.</span>
                  <span class="question-text">{{ q.questionText }}</span>
                  <span class="question-score">（{{ q.score }}分）</span>
                </div>
                <div class="answer-content">
                  <div class="answer-row">
                    <span class="answer-label">学生答案：</span>
                    <span :class="{ 'answer-correct': isCorrect(row, idx, q), 'answer-wrong': !isCorrect(row, idx, q) && isObjective(q.type), 'answer-subjective': !isObjective(q.type) }">
                      {{ getStudentAnswer(row, idx) || '未作答' }}
                    </span>
                  </div>
                  <div v-if="isObjective(q.type)" class="answer-row">
                    <span class="answer-label">正确答案：</span>
                    <span class="answer-correct-answer">{{ q.answer }}</span>
                  </div>
                  <template v-else>
                    <div class="answer-row">
                      <span class="answer-label">参考答案：</span>
                      <span class="answer-correct-answer">{{ q.answer || '暂无' }}</span>
                    </div>
                    <div class="answer-row grade-row">
                      <span class="answer-label">评分：</span>
                      <el-input-number
                        v-model="gradeScores[row.id].scores[idx]"
                        :min="0"
                        :max="q.score"
                        :step="1"
                        size="small"
                        controls-position="right"
                        :disabled="isGraded(row)"
                        style="width: 100px"
                      />
                      <span class="score-unit">/ {{ q.score }}分</span>
                    </div>
                  </template>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { examAPI, examRecordAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { EditPen, Trophy, CircleCheck, Document, User } from '@element-plus/icons-vue'

const route = useRoute()
const examId = route.params.examId
const loading = ref(false)
const exam = ref(null)
const records = ref([])
const questions = ref([])
// 独立的评分状态，避免修改时触发表格重渲染导致展开行收起
const gradeScores = ref({}) // { recordId: { scores: [0,0,...], graded: false, grading: false } }

// 主观题统计
const subjectiveQuestions = computed(() => questions.value.filter(q => q.type === 4 || q.type === 5))
const subjectiveQuestionCount = computed(() => subjectiveQuestions.value.length)
const subjectiveTotalScore = computed(() => subjectiveQuestions.value.reduce((sum, q) => sum + (parseInt(q.score) || 0), 0))

const getQuestionTypeName = (type) => ['', '单选题', '多选题', '判断题', '填空题', '简答题'][type] || '未知'
const getQuestionTypeTag = (type) => ({ 1: '', 2: 'success', 3: 'warning', 4: 'info', 5: 'danger' }[type] || 'info')
const isObjective = (type) => type <= 3

const isCorrect = (row, idx, q) => {
  if (!isObjective(q.type)) return null
  const answers = parseAnswers(row.answersJson)
  const qId = q?.id || (idx + 1)
  const studentAns = (answers[String(qId)] || answers[qId] || '').toString().trim()
  const correctAns = (q.answer || '').toString().trim()
  if (!studentAns) return false
  if (q.type === 2) {
    const a = studentAns.split(',').map(s => s.trim()).sort().join(',')
    const b = correctAns.split(',').map(s => s.trim()).sort().join(',')
    return a === b
  }
  return studentAns.toLowerCase() === correctAns.toLowerCase()
}

const getStudentAnswer = (row, idx) => {
  const answers = parseAnswers(row.answersJson)
  const q = questions.value[idx]
  const qId = q?.id || (idx + 1)
  return answers[String(qId)] || answers[qId] || '-'
}

const parseAnswers = (json) => {
  if (!json) return {}
  try {
    return JSON.parse(json)
  } catch {
    return {}
  }
}

const loadData = async () => {
  loading.value = true
  try {
    const [examRes, recordsRes] = await Promise.all([
      examAPI.detail(examId),
      examRecordAPI.pendingGrade(examId)
    ])
    exam.value = examRes.data
    if (exam.value.questionsJson) {
      try {
        questions.value = JSON.parse(exam.value.questionsJson)
      } catch { questions.value = [] }
    }
    // 初始化批改分数和状态
    records.value = recordsRes.data || []
    const scores = {}
    records.value.forEach(r => {
      scores[r.id] = {
        scores: new Array(questions.value.length).fill(0),
        graded: false,
        grading: false
      }
    })
    gradeScores.value = scores
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

// 计算主观题总分
const getSubjectiveTotal = (row) => {
  const gs = gradeScores.value[row.id]
  if (!gs) return 0
  return gs.scores.reduce((sum, s) => sum + (s || 0), 0)
}

const isGraded = (row) => gradeScores.value[row.id]?.graded || false
const isGrading = (row) => gradeScores.value[row.id]?.grading || false

const submitGrade = async (row) => {
  const gs = gradeScores.value[row.id]
  const subjectiveTotal = gs.scores.reduce((sum, s) => sum + (s || 0), 0)
  gs.grading = true
  try {
    await examRecordAPI.grade({
      recordId: row.id,
      subjectiveScore: subjectiveTotal
    })
    gs.graded = true
    // 更新显示的总分
    const newTotal = (row.score || 0) + subjectiveTotal
    ElMessage.success(`批改完成，总分：${newTotal}分`)
  } catch (e) {
    console.error(e)
  } finally {
    gs.grading = false
  }
}

onMounted(loadData)
</script>

<style scoped>
/* 信息栏 */
.info-bar {
  display: flex;
  align-items: center;
  gap: var(--spacing-lg);
  flex-wrap: wrap;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.info-label {
  color: var(--color-text-secondary);
}

.info-value {
  font-weight: 600;
  color: var(--color-text-primary);
}

.info-actions {
  margin-left: auto;
}

/* 学生单元格 */
.student-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 500;
}

/* 得分样式 */
.score-objective {
  font-weight: 600;
  color: var(--color-primary);
}

.score-subjective {
  font-weight: 600;
  color: var(--color-warning);
}

.score-total {
  font-weight: 600;
  color: var(--color-text-primary);
  font-size: 15px;
}

.score-unit {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-left: 4px;
}

/* 答题详情 */
.answer-detail {
  padding: var(--spacing-lg) var(--spacing-xl);
}

.answer-detail-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: var(--spacing-md);
  padding-bottom: var(--spacing-sm);
  border-bottom: 1px solid var(--color-divider);
}

.answer-item {
  margin-bottom: var(--spacing-md);
  padding: var(--spacing-md) var(--spacing-lg);
  background: var(--color-bg-page);
  border-radius: var(--radius-md);
  border-left: 3px solid var(--color-border);
}

.answer-item-subjective {
  border-left-color: var(--color-warning);
}

.answer-question {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: var(--spacing-sm);
  font-weight: 500;
  line-height: 1.5;
}

.question-index {
  color: var(--color-text-secondary);
  flex-shrink: 0;
}

.question-text {
  flex: 1;
}

.question-score {
  color: var(--color-text-secondary);
  font-weight: normal;
  flex-shrink: 0;
}

.answer-content {
  padding-left: 28px;
}

.answer-row {
  margin-bottom: 4px;
  font-size: 13px;
  line-height: 1.6;
}

.grade-row {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.answer-label {
  color: var(--color-text-secondary);
}

.answer-correct {
  color: var(--color-success);
  font-weight: 500;
}

.answer-wrong {
  color: var(--color-danger);
}

.answer-subjective {
  color: var(--color-text-regular);
  background: var(--color-bg-sidebar-hover);
  padding: 4px 8px;
  border-radius: var(--radius-sm);
  display: inline-block;
}

.answer-correct-answer {
  color: var(--color-success);
  font-weight: 500;
}
</style>
