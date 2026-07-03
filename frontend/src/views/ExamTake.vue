<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>参加考试 - {{ exam?.examName }}</span>
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </template>

    <div v-if="exam && !showResult">
      <el-descriptions :column="3" border>
        <el-descriptions-item label="总分">{{ exam.totalScore }}分</el-descriptions-item>
        <el-descriptions-item label="及格线">{{ exam.passScore }}分</el-descriptions-item>
        <el-descriptions-item label="时长">{{ exam.duration }}分钟</el-descriptions-item>
        <el-descriptions-item label="题数">{{ questions.length }}题</el-descriptions-item>
        <el-descriptions-item label="每题分值">{{ scorePerQuestion }}分</el-descriptions-item>
      </el-descriptions>

      <h3 style="margin-top:24px">试题</h3>
      <div v-for="(q, i) in questions" :key="i" class="question-item">
        <p class="question-title">{{ i + 1 }}. {{ q.question }} <span class="score-tag">（{{ getScore(i) }}分）</span></p>
        <el-radio-group v-model="answers[i]" style="display:flex;flex-direction:column;gap:8px;margin-top:8px">
          <el-radio v-for="(opt, j) in q.options" :key="j" :label="opt">{{ opt }}</el-radio>
        </el-radio-group>
      </div>

      <el-button type="primary" size="large" @click="handleSubmit" :loading="submitting" style="margin-top:20px">提交试卷</el-button>
    </div>

    <!-- 考试结果展示 -->
    <div v-if="showResult">
      <el-result
        :icon="resultData.isPassed ? 'success' : 'warning'"
        :title="resultData.isPassed ? '恭喜，考试通过！' : '很遗憾，考试未通过'"
        :sub-title="`您的得分：${resultData.score}分 / ${exam.totalScore}分（及格线：${exam.passScore}分）`"
      >
        <template #extra>
          <el-button type="primary" @click="$router.push('/exam')">返回考试列表</el-button>
        </template>
      </el-result>

      <h3 style="margin-top:24px">答题详情</h3>
      <div v-for="(q, i) in questions" :key="i" class="question-item" :class="getQuestionClass(i)">
        <div class="question-header">
          <p class="question-title">{{ i + 1 }}. {{ q.question }} <span class="score-tag">（{{ getScore(i) }}分）</span></p>
          <el-tag :type="getAnswerStatus(i) ? 'success' : 'danger'" size="small">
            {{ getAnswerStatus(i) ? '✓ 正确' : '✗ 错误' }}
          </el-tag>
        </div>
        <div class="options-list">
          <p v-for="(opt, j) in q.options" :key="j" :class="getOptionClass(i, j)">
            {{ opt }}
            <span v-if="opt === q.answer && answers[i] === q.answer" class="correct-mark">（您的答案，正确）</span>
            <span v-else-if="opt === q.answer" class="correct-mark">（正确答案）</span>
            <span v-else-if="answers[i] === opt" class="wrong-mark">（您的答案）</span>
          </p>
        </div>
        <p class="score-result">得分：{{ getAnswerStatus(i) ? getScore(i) : 0 }}分</p>
      </div>

      <el-divider />
      <el-descriptions :column="2" border>
        <el-descriptions-item label="总题数">{{ questions.length }}题</el-descriptions-item>
        <el-descriptions-item label="答对题数">{{ correctCount }}题</el-descriptions-item>
        <el-descriptions-item label="您的得分"><span style="font-size:20px;font-weight:bold;color:#409EFF">{{ resultData.score }}分</span></el-descriptions-item>
        <el-descriptions-item label="正确率">{{ questions.length ? ((correctCount / questions.length) * 100).toFixed(1) : 0 }}%</el-descriptions-item>
      </el-descriptions>
    </div>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { examAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const exam = ref(null)
const questions = ref([])
const answers = ref([])
const showResult = ref(false)
const resultData = ref({ score: 0, isPassed: false })
const submitting = ref(false)

// 每题分值（从试题JSON中获取，或按总分均分）
const getScore = (index) => {
  const q = questions.value[index]
  if (q && q.score) return q.score
  if (!exam.value || !questions.value.length) return 0
  return Math.round(exam.value.totalScore / questions.value.length)
}

const scorePerQuestion = computed(() => {
  if (questions.value.length === 0) return 0
  return getScore(0)
})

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

    // 从后端 questionsJson 解析真实试题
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
  } catch (e) {
    ElMessage.error('加载考试失败')
    router.push('/exam')
  }
})

const getAnswerStatus = (index) => {
  return answers.value[index] === questions.value[index]?.answer
}

const getQuestionClass = (index) => {
  return getAnswerStatus(index) ? 'question-correct' : 'question-wrong'
}

const getOptionClass = (questionIndex, optionIndex) => {
  const q = questions.value[questionIndex]
  const selectedAnswer = answers.value[questionIndex]
  const optionValue = q.options[optionIndex]
  if (optionValue === q.answer) return 'option-correct'
  if (optionValue === selectedAnswer && optionValue !== q.answer) return 'option-wrong'
  return ''
}

const handleSubmit = async () => {
  const unanswered = answers.value.filter(a => a === null).length
  if (unanswered > 0) {
    try {
      await ElMessageBox.confirm(`还有 ${unanswered} 道题未作答，确定要提交吗？`, '提示', { type: 'warning' })
    } catch {
      return
    }
  }

  // 计算得分
  let score = 0
  questions.value.forEach((q, i) => {
    if (answers.value[i] === q.answer) {
      score += getScore(i)
    }
  })

  const isPassed = score >= exam.value.passScore

  submitting.value = true
  try {
    await examAPI.submit({
      examId: exam.value.id,
      studentId: userStore.userInfo?.userId || 4,
      answersJson: JSON.stringify(answers.value),
      score: score
    })

    resultData.value = { score, isPassed }
    showResult.value = true
  } catch (e) {
    ElMessage.error('提交失败，请重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.question-item {
  margin-bottom: 20px;
  padding: 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}
.question-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}
.question-title {
  font-weight: 600;
  margin-bottom: 8px;
}
.score-tag {
  font-size: 12px;
  color: #909399;
  font-weight: normal;
}
.question-correct {
  border-color: #67c23a;
  background: #f0f9eb;
}
.question-wrong {
  border-color: #f56c6c;
  background: #fef0f0;
}
.options-list p {
  padding: 6px 12px;
  margin: 4px 0;
  border-radius: 4px;
}
.option-correct {
  background: #f0f9eb;
  color: #67c23a;
  font-weight: 600;
}
.option-wrong {
  background: #fef0f0;
  color: #f56c6c;
  text-decoration: line-through;
}
.correct-mark {
  color: #67c23a;
  font-size: 12px;
  margin-left: 8px;
}
.wrong-mark {
  color: #f56c6c;
  font-size: 12px;
  margin-left: 8px;
}
.score-result {
  text-align: right;
  color: #409eff;
  font-weight: 600;
  margin-top: 8px;
}
</style>
