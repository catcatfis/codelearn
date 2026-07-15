<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon :size="24"><DocumentChecked /></el-icon>
      <span>参加考试</span>
      <span v-if="exam" class="page-title-count">{{ exam.examName }}</span>
    </div>

    <!-- 考试信息 -->
    <div v-if="exam && !showResult" class="section-card info-bar animate-fade-in">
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
        <el-icon :size="16"><Timer /></el-icon>
        <span class="info-label">时长</span>
        <span class="info-value">{{ exam.duration }}分钟</span>
      </div>
      <el-divider direction="vertical" />
      <div class="info-item">
        <el-icon :size="16"><Document /></el-icon>
        <span class="info-label">题数</span>
        <span class="info-value">{{ questions.length }}题</span>
      </div>
      <el-divider direction="vertical" />
      <div class="info-item">
        <el-icon :size="16"><AlarmClock /></el-icon>
        <span class="info-label">剩余时间</span>
        <span :class="['info-value', { 'time-warning': remainingMinutes <= 5 && remainingMinutes > 0, 'time-danger': remainingMinutes <= 0 }]">
          {{ formatTime(remainingSeconds) }}
        </span>
      </div>
      <div class="info-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <!-- 试题区域 -->
    <div v-if="exam && !showResult" class="section-card animate-fade-in" style="animation-delay: 0.1s">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">试题</span>
        </div>
      </div>

      <div v-for="(q, i) in questions" :key="i" class="question-item">
        <div class="question-title-row">
          <span class="question-index">{{ i + 1 }}.</span>
          <span class="question-text">{{ q.questionText || q.question }}</span>
          <el-tag size="small" type="info" class="type-tag">{{ ['', '单选', '多选', '判断', '填空', '简答'][q.type] || '' }}</el-tag>
          <span class="score-tag">（{{ getScore(i) }}分）</span>
        </div>

        <!-- 单选题 -->
        <template v-if="q.type === 1">
          <el-radio-group v-model="answers[i]" class="option-group">
            <el-radio v-for="(opt, j) in q.options" :key="j" :value="String.fromCharCode(65 + j)" class="option-item">
              <span class="option-label">{{ String.fromCharCode(65 + j) }}.</span>
              <span class="option-content">{{ opt }}</span>
            </el-radio>
          </el-radio-group>
        </template>

        <!-- 多选题 -->
        <template v-else-if="q.type === 2">
          <el-checkbox-group v-model="multiAnswers[i]" class="option-group">
            <el-checkbox v-for="(opt, j) in q.options" :key="j" :value="String.fromCharCode(65 + j)" class="option-item">
              <span class="option-label">{{ String.fromCharCode(65 + j) }}.</span>
              <span class="option-content">{{ opt }}</span>
            </el-checkbox>
          </el-checkbox-group>
        </template>

        <!-- 判断题 -->
        <template v-else-if="q.type === 3">
          <el-radio-group v-model="answers[i]" class="option-group">
            <el-radio value="正确" class="option-item">正确</el-radio>
            <el-radio value="错误" class="option-item">错误</el-radio>
          </el-radio-group>
        </template>

        <!-- 填空题 -->
        <template v-else-if="q.type === 4">
          <el-input v-model="answers[i]" placeholder="请输入答案" class="answer-input" />
        </template>

        <!-- 简答题 -->
        <template v-else-if="q.type === 5">
          <el-input v-model="answers[i]" type="textarea" :rows="4" placeholder="请输入答案" class="answer-input" />
        </template>

        <!-- 兼容旧格式 -->
        <template v-else>
          <el-radio-group v-model="answers[i]" class="option-group">
            <el-radio v-for="(opt, j) in q.options" :key="j" :value="String.fromCharCode(65 + j)" class="option-item">
              <span class="option-label">{{ String.fromCharCode(65 + j) }}.</span>
              <span class="option-content">{{ opt }}</span>
            </el-radio>
          </el-radio-group>
        </template>
      </div>

      <div class="submit-area">
        <el-button type="primary" size="large" @click="handleSubmit" :loading="submitting">提交试卷</el-button>
      </div>
    </div>

    <!-- 考试结果 -->
    <div v-if="showResult" class="section-card animate-fade-in">
      <div class="result-section">
        <el-result
          :icon="resultData.isPassed ? 'success' : 'warning'"
          :title="resultData.isPassed ? '恭喜，考试通过！' : '很遗憾，考试未通过'"
          :sub-title="`您的得分：${resultData.score}分 / ${exam.totalScore}分（及格线：${exam.passScore}分）`"
        >
          <template #extra>
            <el-button type="primary" @click="$router.push('/exam')">返回考试列表</el-button>
          </template>
        </el-result>
      </div>

      <el-divider />

      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">答题详情</span>
        </div>
      </div>

      <div v-for="(q, i) in questions" :key="i" class="question-item" :class="getQuestionClass(i)">
        <div class="question-header">
          <div class="question-title-row">
            <span class="question-index">{{ i + 1 }}.</span>
            <span class="question-text">{{ q.questionText || q.question }}</span>
            <el-tag size="small" type="info" class="type-tag">{{ ['', '单选', '多选', '判断', '填空', '简答'][q.type] || '' }}</el-tag>
            <span class="score-tag">（{{ getScore(i) }}分）</span>
          </div>
          <template v-if="q.type === 1 || q.type === 2 || q.type === 3">
            <el-tag :type="getAnswerStatus(i) ? 'success' : 'danger'" size="small">
              {{ getAnswerStatus(i) ? '正确' : '错误' }}
            </el-tag>
          </template>
          <template v-else>
            <el-tag type="info" size="small">待批改</el-tag>
          </template>
        </div>

        <!-- 单选题/判断题结果 -->
        <template v-if="q.type === 1 || q.type === 3">
          <div class="options-list">
            <template v-if="q.type === 1">
              <p v-for="(opt, j) in q.options" :key="j" :class="getOptionClass(i, j, String.fromCharCode(65 + j))">
                {{ String.fromCharCode(65 + j) }}. {{ opt }}
                <span v-if="getOptionValue(i) === String.fromCharCode(65 + j) && String.fromCharCode(65 + j) === q.answer" class="correct-mark">（您的答案，正确）</span>
                <span v-else-if="String.fromCharCode(65 + j) === q.answer" class="correct-mark">（正确答案）</span>
                <span v-else-if="getOptionValue(i) === String.fromCharCode(65 + j)" class="wrong-mark">（您的答案）</span>
              </p>
            </template>
            <template v-else>
              <p :class="getOptionValue(i) === q.answer ? 'option-correct' : (getOptionValue(i) ? 'option-wrong' : '')">
                您的答案：{{ getOptionValue(i) || '未作答' }}
              </p>
              <p class="option-correct">正确答案：{{ q.answer }}</p>
            </template>
          </div>
        </template>

        <!-- 多选题结果 -->
        <template v-else-if="q.type === 2">
          <div class="options-list">
            <p v-for="(opt, j) in q.options" :key="j" :class="getMultiOptionClass(i, j)">
              {{ String.fromCharCode(65 + j) }}. {{ opt }}
              <span v-if="isMultiOptionSelected(i, String.fromCharCode(65 + j)) && isMultiOptionInAnswer(q.answer, String.fromCharCode(65 + j))" class="correct-mark">（您的答案，正确）</span>
              <span v-else-if="isMultiOptionInAnswer(q.answer, String.fromCharCode(65 + j))" class="correct-mark">（正确答案）</span>
              <span v-else-if="isMultiOptionSelected(i, String.fromCharCode(65 + j))" class="wrong-mark">（您的答案）</span>
            </p>
          </div>
        </template>

        <!-- 填空/简答题结果 -->
        <template v-else>
          <p class="answer-text">您的答案：{{ getOptionValue(i) || '未作答' }}</p>
          <p class="answer-text answer-reference">参考答案：{{ q.answer || '暂无' }}</p>
        </template>

        <p class="score-result">得分：{{ (q.type === 1 || q.type === 2 || q.type === 3) ? (getAnswerStatus(i) ? getScore(i) : 0) : '待批改' }}</p>
      </div>

      <el-divider />

      <el-descriptions :column="2" border>
        <el-descriptions-item label="总题数">{{ questions.length }}题</el-descriptions-item>
        <el-descriptions-item label="答对题数">{{ correctCount }}题</el-descriptions-item>
        <el-descriptions-item label="您的得分"><span style="font-size:20px;font-weight:bold;color:#409EFF">{{ resultData.score }}分</span></el-descriptions-item>
        <el-descriptions-item label="正确率">{{ questions.length ? ((correctCount / questions.length) * 100).toFixed(1) : 0 }}%</el-descriptions-item>
      </el-descriptions>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { examAPI, examRecordAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { DocumentChecked, Trophy, CircleCheck, Timer, Document, AlarmClock } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const exam = ref(null)
const questions = ref([])
const answers = ref([])
const multiAnswers = reactive({})
const showResult = ref(false)
const resultData = ref({ score: 0, isPassed: false })
const submitting = ref(false)

const remainingSeconds = ref(0)
let timer = null
const examStartTime = ref('')

const remainingMinutes = computed(() => Math.floor(remainingSeconds.value / 60))

const formatTime = (seconds) => {
  if (seconds <= 0) return '00:00'
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
}

const startTimer = (durationMinutes) => {
  remainingSeconds.value = durationMinutes * 60
  timer = setInterval(() => {
    remainingSeconds.value--
    if (remainingSeconds.value <= 0) {
      remainingSeconds.value = 0
      clearInterval(timer)
      timer = null
      ElMessage.warning('考试时间已到，系统将自动交卷')
      handleSubmit(true)
    }
  }, 1000)
}

onBeforeUnmount(() => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
})

const getScore = (index) => {
  const q = questions.value[index]
  if (q && q.score) return q.score
  if (!exam.value || !questions.value.length) return 0
  return Math.round(exam.value.totalScore / questions.value.length)
}

const correctCount = computed(() => {
  return questions.value.filter((q, i) => answers.value[i] === q.answer).length
})

onMounted(async () => {
  try {
    const res = await examAPI.detail(route.params.id)
    exam.value = res.data

    if (exam.value.status === 0) {
      ElMessage.warning('考试尚未开始')
      router.push('/exam')
      return
    }
    if (exam.value.status === 2) {
      ElMessage.warning('考试已结束')
      router.push('/exam')
      return
    }

    // 记录考试开始时间（yyyy-MM-dd HH:mm:ss 格式，兼容后端 LocalDateTime）
    const now = new Date()
    const pad = (n) => String(n).padStart(2, '0')
    examStartTime.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`

    if (exam.value.questionsJson) {
      try {
        const parsed = JSON.parse(exam.value.questionsJson)
        if (Array.isArray(parsed) && parsed.length > 0) {
          questions.value = parsed
        } else {
          questions.value = []
        }
      } catch (e) {
        console.error('解析试题JSON失败:', e)
        questions.value = []
      }
    }

    answers.value = new Array(questions.value.length).fill(null)

    questions.value.forEach((q, i) => {
      if (q.type === 2) {
        multiAnswers[i] = []
      }
    })

    if (exam.value.duration > 0) {
      startTimer(exam.value.duration)
    }
  } catch (e) {
    ElMessage.error('加载考试失败')
    router.push('/exam')
  }
})

const getAnswerStatus = (index) => {
  const q = questions.value[index]
  if (!q) return false
  const studentAnswer = getOptionValue(index)
  if (!studentAnswer) return false

  if (q.type === 1 || q.type === 3) {
    return studentAnswer === q.answer
  } else if (q.type === 2) {
    const correctList = (q.answer || '').split(',').map(s => s.trim()).filter(s => s).sort()
    const studentList = studentAnswer.split(',').map(s => s.trim()).filter(s => s).sort()
    return correctList.join(',') === studentList.join(',')
  }
  return false
}

const getOptionValue = (index) => {
  const q = questions.value[index]
  if (!q) return ''
  if (q.type === 2) {
    const selected = multiAnswers[index] || []
    return selected.length > 0 ? selected.sort().join(',') : ''
  }
  return answers.value[index] || ''
}

const getQuestionClass = (index) => {
  const q = questions.value[index]
  if (!q || q.type === 4 || q.type === 5) return 'question-pending'
  return getAnswerStatus(index) ? 'question-correct' : 'question-wrong'
}

const getOptionClass = (questionIndex, optionIndex, optionValue) => {
  const q = questions.value[questionIndex]
  const selectedAnswer = getOptionValue(questionIndex)
  if (optionValue === q.answer && optionValue === selectedAnswer) return 'option-correct'
  if (optionValue === q.answer) return 'option-correct'
  if (optionValue === selectedAnswer && optionValue !== q.answer) return 'option-wrong'
  return ''
}

const isMultiOptionSelected = (questionIndex, optionValue) => {
  const selected = multiAnswers[questionIndex] || []
  return selected.includes(optionValue)
}

const isMultiOptionInAnswer = (answer, optionValue) => {
  if (!answer) return false
  return answer.split(',').map(s => s.trim()).includes(optionValue)
}

const getMultiOptionClass = (questionIndex, optionIndex) => {
  const optionValue = String.fromCharCode(65 + optionIndex)
  const q = questions.value[questionIndex]
  const isSelected = isMultiOptionSelected(questionIndex, optionValue)
  const isInAnswer = isMultiOptionInAnswer(q.answer, optionValue)
  if (isSelected && isInAnswer) return 'option-correct'
  if (isSelected && !isInAnswer) return 'option-wrong'
  if (!isSelected && isInAnswer) return 'option-correct'
  return ''
}

const handleSubmit = async (autoSubmit = false) => {
  if (submitting.value) return

  const answersMap = {}
  questions.value.forEach((q, i) => {
    const qId = q.id || (i + 1)
    if (q.type === 2) {
      const selected = multiAnswers[i] || []
      if (selected.length > 0) {
        answersMap[qId] = selected.sort().join(',')
      }
    } else if (answers.value[i] !== null && answers.value[i] !== '') {
      answersMap[qId] = answers.value[i]
    }
  })

  const unanswered = questions.value.length - Object.keys(answersMap).length
  if (!autoSubmit && unanswered > 0) {
    try {
      await ElMessageBox.confirm(`还有 ${unanswered} 道题未作答，确定要提交吗？`, '提示', { type: 'warning' })
    } catch {
      return
    }
  }

  submitting.value = true
  try {
    const res = await examRecordAPI.submit({
      examId: exam.value.id,
      studentId: userStore.userInfo?.userId || 4,
      answersJson: JSON.stringify(answersMap)
    })

    const record = res.data
    resultData.value = { score: (record.score || 0) + (record.subjectiveScore || 0), isPassed: record.isPassed === 1 }
    showResult.value = true

    if (timer) {
      clearInterval(timer)
      timer = null
    }
  } catch (e) {
    ElMessage.error('提交失败，请重试')
  } finally {
    submitting.value = false
  }
}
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

.time-warning {
  color: #e6a23c;
}

.time-danger {
  color: #f56c6c;
  animation: blink 1s infinite;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

/* 题目卡片 */
.question-item {
  margin-bottom: 20px;
  padding: 20px 24px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-bg-card);
}

.question-title-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 16px;
  font-weight: 600;
  line-height: 1.5;
}

.question-index {
  color: var(--color-text-secondary);
  flex-shrink: 0;
}

.question-text {
  flex: 1;
  word-break: break-word;
}

.type-tag {
  flex-shrink: 0;
}

.score-tag {
  font-size: 12px;
  color: var(--color-text-secondary);
  font-weight: normal;
  flex-shrink: 0;
}

/* 选项区域 */
.option-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-start;
}

.option-group :deep(.el-radio),
.option-group :deep(.el-checkbox) {
  margin-right: 0;
  height: auto;
  align-items: flex-start;
  padding: 6px 12px;
  border-radius: 6px;
  transition: background 0.2s;
  width: 100%;
}

.option-group :deep(.el-radio:hover),
.option-group :deep(.el-checkbox:hover) {
  background: var(--color-primary-lighter);
}

.option-group :deep(.el-radio__label),
.option-group :deep(.el-checkbox__label) {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  white-space: normal;
  word-break: break-word;
  line-height: 1.5;
  padding-left: 8px;
}

.option-label {
  font-weight: 600;
  color: var(--color-text-secondary);
  flex-shrink: 0;
}

.option-content {
  flex: 1;
}

.answer-input {
  margin-top: 8px;
  max-width: 600px;
}

/* 提交区域 */
.submit-area {
  margin-top: 32px;
  padding-top: 20px;
  border-top: 1px solid var(--color-divider);
  text-align: center;
}

/* 答题结果 */
.result-section {
  padding: 20px 0;
}

.question-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.question-correct {
  border-color: var(--color-success);
  background: #f0f9eb;
}

.question-wrong {
  border-color: var(--color-danger);
  background: #fef0f0;
}

.question-pending {
  border-color: #e6a23c;
  background: #fdf6ec;
}

.options-list p {
  padding: 8px 16px;
  margin: 4px 0;
  border-radius: 6px;
}

.option-correct {
  background: #f0f9eb;
  color: var(--color-success);
  font-weight: 600;
}

.option-wrong {
  background: #fef0f0;
  color: var(--color-danger);
  text-decoration: line-through;
}

.correct-mark {
  color: var(--color-success);
  font-size: 12px;
  margin-left: 8px;
}

.wrong-mark {
  color: var(--color-danger);
  font-size: 12px;
  margin-left: 8px;
}

.score-result {
  text-align: right;
  color: var(--color-primary);
  font-weight: 600;
  margin-top: 12px;
  padding-top: 8px;
  border-top: 1px dashed var(--color-divider);
}

.answer-text {
  padding: 8px 16px;
  margin: 4px 0;
  border-radius: 6px;
  color: var(--color-text-regular);
}

.answer-reference {
  color: var(--color-success);
  font-weight: 600;
}
</style>
