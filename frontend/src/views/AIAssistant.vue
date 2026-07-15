<template>
  <el-card>
    <template #header><span>🤖 AI 智能助手</span></template>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="智能问答" name="chat">
        <div class="chat-container">
          <div class="chat-messages" ref="chatMessages">
            <div v-for="(msg, i) in chatHistory" :key="i" :class="['chat-msg', msg.role]">
              <div class="msg-content" v-html="msg.role === 'ai' ? renderMarkdown(msg.content) : msg.content"></div>
              <span v-if="msg.role === 'ai' && isSending && i === chatHistory.length - 1" class="typing-cursor"></span>
              <div class="msg-time">{{ msg.time }}</div>
            </div>
          </div>
          <div class="chat-input">
            <el-input v-model="chatInput" placeholder="输入你的问题..." @keyup.enter="sendMessage" :disabled="isSending" />
            <el-button type="primary" @click="sendMessage" :loading="isSending" style="margin-left:8px">{{ isSending ? '回答中...' : '发送' }}</el-button>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="学习建议" name="advice">
        <el-button type="primary" @click="getAdvice" :loading="loadingAdvice">获取学习建议</el-button>
        <el-empty v-if="loadingAdvice" description="AI 正在分析您的学习情况，请稍候..." />
        <div v-else-if="advice" class="advice-card">
          <div class="advice-header">
            <span class="advice-title">📊 学习分析报告</span>
            <el-tag :type="advice.avgScore >= 85 ? 'success' : advice.avgScore >= 75 ? 'warning' : advice.avgScore >= 60 ? '' : 'danger'" size="large">
              平均分：{{ advice.avgScore || '暂无' }}
            </el-tag>
          </div>
          <div class="advice-section">
            <div class="advice-content" v-html="renderMarkdown(advice.advice)"></div>
          </div>
          <div class="advice-section" v-if="advice.focusPoints && advice.focusPoints.length">
            <div class="advice-section-title">🎯 学习要点</div>
            <div class="advice-list">
              <div v-for="(item, i) in advice.focusPoints" :key="i" class="advice-list-item">
                <span class="advice-list-num">{{ i + 1 }}</span>
                <span>{{ item }}</span>
              </div>
            </div>
          </div>
          <div class="advice-section" v-if="advice.nextSteps && advice.nextSteps.length">
            <div class="advice-section-title">🚀 下一步行动</div>
            <div class="advice-list">
              <div v-for="(item, i) in advice.nextSteps" :key="i" class="advice-list-item">
                <span class="advice-list-num advice-list-num--blue">{{ i + 1 }}</span>
                <span>{{ item }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="自动出题" name="questions">
        <!-- 生成参数 -->
        <el-form v-if="!quizStarted" :inline="true">
          <el-form-item label="主题"><el-input v-model="genTopic" placeholder="例如：Java基础" /></el-form-item>
          <el-form-item label="数量"><el-input-number v-model="genCount" :min="1" :max="10" /></el-form-item>
          <el-form-item label="难度"><el-select v-model="genDifficulty" placeholder="请选择难度" style="width:120px"><el-option label="简单" value="简单" /><el-option label="中等" value="中等" /><el-option label="困难" value="困难" /></el-select></el-form-item>
          <el-form-item><el-button type="primary" @click="generateQuestions" :loading="generating">生成试题</el-button></el-form-item>
        </el-form>
        <el-empty v-if="generating" description="正在生成试题，AI 生成需要一段时间，请耐心等待..." />

        <!-- 答题模式 -->
        <template v-else-if="quizStarted && !quizSubmitted">
          <div class="quiz-info-bar">
            <span class="quiz-info-item">📝 共 {{ generatedQs.length }} 题</span>
            <span class="quiz-info-item">✅ 已答 {{ quizAnsweredCount }} / {{ generatedQs.length }} 题</span>
            <el-button type="primary" @click="submitQuiz">提交答案</el-button>
          </div>
          <div v-for="(q, i) in generatedQs" :key="i" class="quiz-question-item">
            <div class="quiz-question-header">
              <span class="quiz-question-index">{{ i + 1 }}.</span>
              <span class="quiz-question-text">{{ q.question }}</span>
              <el-tag size="small" type="info">{{ q.difficulty || genDifficulty }}</el-tag>
            </div>
            <div v-if="q.options" class="quiz-options">
              <el-radio-group v-model="quizAnswers[i]" class="quiz-radio-group">
                <el-radio v-for="(opt, j) in q.options.split('\n').filter(o => o.trim())" :key="j" :value="opt.trim().charAt(0)" class="quiz-radio-item">
                  {{ opt.trim() }}
                </el-radio>
              </el-radio-group>
            </div>
          </div>
        </template>

        <!-- 答题结果 -->
        <template v-else-if="quizStarted && quizSubmitted">
          <el-result
            :icon="quizResult.passRate >= 60 ? 'success' : 'warning'"
            :title="quizResult.passRate >= 60 ? '测试完成！' : '继续加油！'"
            :sub-title="`得分：${quizResult.score}/${quizResult.totalScore}（正确率 ${quizResult.passRate}%）`"
          >
            <template #extra>
              <el-button type="primary" @click="resetQuiz">重新出题</el-button>
              <el-button @click="retryQuiz">重新作答</el-button>
            </template>
          </el-result>
          <div v-for="(q, i) in generatedQs" :key="i" class="quiz-question-item" :class="quizResult.details[i].correct ? 'quiz-correct' : 'quiz-wrong'">
            <div class="quiz-question-header">
              <span class="quiz-question-index">{{ i + 1 }}.</span>
              <span class="quiz-question-text">{{ q.question }}</span>
              <el-tag :type="quizResult.details[i].correct ? 'success' : 'danger'" size="small">
                {{ quizResult.details[i].correct ? '正确' : '错误' }}
              </el-tag>
            </div>
            <div v-if="q.options" class="quiz-options-result">
              <p v-for="(opt, j) in q.options.split('\n').filter(o => o.trim())" :key="j"
                 :class="getQuizOptionClass(i, opt.trim())">
                {{ opt.trim() }}
                <span v-if="opt.trim().charAt(0) === q.answer && opt.trim().charAt(0) === quizAnswers[i]" class="quiz-mark-correct">（你的答案 ✓）</span>
                <span v-else-if="opt.trim().charAt(0) === q.answer" class="quiz-mark-correct">（正确答案）</span>
                <span v-else-if="opt.trim().charAt(0) === quizAnswers[i]" class="quiz-mark-wrong">（你的答案 ✗）</span>
              </p>
            </div>
          </div>
          <el-descriptions :column="3" border style="margin-top:16px">
            <el-descriptions-item label="总题数">{{ generatedQs.length }} 题</el-descriptions-item>
            <el-descriptions-item label="答对">{{ quizResult.correctCount }} 题</el-descriptions-item>
            <el-descriptions-item label="答错">{{ generatedQs.length - quizResult.correctCount }} 题</el-descriptions-item>
          </el-descriptions>
        </template>

        <el-empty v-else description="点击上方按钮开始生成试题" />
      </el-tab-pane>

      <el-tab-pane label="知识图谱" name="graph">
        <div ref="graphChart" style="height:400px"></div>
      </el-tab-pane>

      <el-tab-pane label="学习路径" name="path">
        <el-form :inline="true">
          <el-form-item label="学习目标"><el-input v-model="pathGoal" placeholder="例如：成为Java高级工程师" /></el-form-item>
          <el-form-item><el-button type="primary" @click="getLearningPath" :loading="loadingPath">生成学习路径</el-button></el-form-item>
        </el-form>
        <el-empty v-if="loadingPath" description="AI 正在为您规划学习路径，请稍候..." />
        <el-timeline v-else-if="learningPath" style="margin-top:20px">
          <el-timeline-item v-for="stage in learningPath" :key="stage.stage"
            :timestamp="`第${stage.stage}阶段 - ${stage.name}（${stage.duration}）`" placement="top">
            <el-card>{{ stage.content }}</el-card>
          </el-timeline-item>
        </el-timeline>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { ref, nextTick, watch, computed } from 'vue'
import * as echarts from 'echarts'
import { marked } from 'marked'
import { aiAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { Notebook, List } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const userStore = useUserStore()
const activeTab = ref('chat')
const chatInput = ref('')
const chatHistory = ref([{ role: 'ai', content: '你好！我是 码上学 AI 智能助手，有什么可以帮你的？', time: new Date().toLocaleTimeString() }])
const chatMessages = ref(null)
const advice = ref(null)
const genTopic = ref('Java基础')
const genCount = ref(5)
const genDifficulty = ref('中等')
const generatedQs = ref([])
const graphChart = ref(null)
let chartInstance = null
const pathGoal = ref('')
const learningPath = ref(null)
const generating = ref(false)
const loadingAdvice = ref(false)
const loadingPath = ref(false)

// 答题状态
const quizStarted = ref(false)
const quizSubmitted = ref(false)
const quizAnswers = ref([])
const quizResult = ref({ score: 0, totalScore: 0, correctCount: 0, passRate: 0, details: [] })
const quizAnsweredCount = computed(() => quizAnswers.value.filter(v => v != null && v !== '').length)

const isSending = ref(false)

const renderMarkdown = (content) => {
  if (!content) return ''
  // 修复 AI 返回的不规范 Markdown（#和文字之间缺少空格）
  let fixed = content
    // 修复标题：##标题 → ## 标题（匹配行首或换行后）
    .replace(/(^|\n)(#{1,6})([^#\s])/g, '$1$2 $3')
    // 修复列表项：-文字 → - 文字（匹配行首或换行后）
    .replace(/(^|\n)(\s*)-([^\s-])/g, '$1$2- $3')
    // 修复编号列表：1.文字 → 1. 文字
    .replace(/(^|\n)(\s*\d+)\.([^\s])/g, '$1$2. $3')
  return marked.parse(fixed)
}

const sendMessage = async () => {
  if (!chatInput.value.trim() || isSending.value) return
  const q = chatInput.value
  chatHistory.value.push({ role: 'user', content: q, time: new Date().toLocaleTimeString() })
  chatInput.value = ''
  isSending.value = true
  await nextTick(); chatMessages.value.scrollTop = chatMessages.value.scrollHeight

  // 添加 AI 消息占位符（流式填充）
  const aiMsgIndex = chatHistory.value.length
  chatHistory.value.push({ role: 'ai', content: '', time: new Date().toLocaleTimeString() })

  try {
    const response = await aiAPI.chatStream({ question: q })
    if (!response.ok) {
      chatHistory.value[aiMsgIndex].content = 'AI 服务请求失败，请稍后再试。'
      isSending.value = false
      return
    }
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let streamDone = false

    while (!streamDone) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() // 保留不完整的行

      for (const line of lines) {
        if (line.startsWith('event:')) {
          continue
        }
        if (line.startsWith('data:')) {
          const data = line.substring(5).trim()
          if (data === '[DONE]') {
            streamDone = true
            break
          }
          try {
            chatHistory.value[aiMsgIndex].content += data
            await nextTick()
            chatMessages.value.scrollTop = chatMessages.value.scrollHeight
          } catch (e) { /* skip */ }
        }
      }
    }
    // 处理缓冲区剩余内容
    if (buffer.trim()) {
      const lines = buffer.split('\n')
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.substring(5).trim()
          if (data !== '[DONE]') {
            chatHistory.value[aiMsgIndex].content += data
          }
        }
      }
    }
    if (!chatHistory.value[aiMsgIndex].content) {
      chatHistory.value[aiMsgIndex].content = 'AI 未能生成回复，请重新提问。'
    }
  } catch (err) {
    console.error('SSE 流式请求失败:', err)
    // 回退到同步请求
    try {
      const res = await aiAPI.chat({ question: q })
      chatHistory.value[aiMsgIndex].content = res.data.answer
    } catch (e) {
      chatHistory.value[aiMsgIndex].content = 'AI 服务异常，请稍后再试。'
    }
  } finally {
    isSending.value = false
    await nextTick()
    chatMessages.value.scrollTop = chatMessages.value.scrollHeight
  }
}

const getAdvice = async () => {
  loadingAdvice.value = true
  try {
    const res = await aiAPI.studyAdvice({ studentId: userStore.userInfo?.userId || 4 })
    advice.value = res.data
  } catch (e) {
    console.error('获取学习建议失败:', e)
  } finally {
    loadingAdvice.value = false
  }
}

const generateQuestions = async () => {
  generating.value = true
  generatedQs.value = []
  quizStarted.value = false
  quizSubmitted.value = false
  try {
    const res = await aiAPI.generateQuestions({ topic: genTopic.value, count: genCount.value, difficulty: genDifficulty.value })
    if (res.data && res.data.questions) {
      generatedQs.value = res.data.questions
      quizAnswers.value = new Array(res.data.questions.length).fill(null)
      quizStarted.value = true
    } else {
      ElMessage.warning(res.msg || '生成试题失败')
    }
  } catch (e) {
    const detail = e.response?.data?.msg || e.message || '生成试题失败'
    ElMessage.error(detail)
    console.error('生成试题失败:', e)
  } finally {
    generating.value = false
  }
}

const submitQuiz = () => {
  const unanswered = quizAnswers.value.filter(v => v == null || v === '').length
  if (unanswered > 0) {
    ElMessage.warning(`还有 ${unanswered} 道题未作答，请完成后再提交`)
    return
  }
  const questions = generatedQs.value
  let correctCount = 0
  const details = questions.map((q, i) => {
    const correct = quizAnswers.value[i] === q.answer
    if (correct) correctCount++
    return { correct }
  })
  const totalScore = questions.length * 10
  const score = correctCount * 10
  const passRate = questions.length > 0 ? Math.round((correctCount / questions.length) * 100) : 0
  quizResult.value = { score, totalScore, correctCount, passRate, details }
  quizSubmitted.value = true
  ElMessage.success('提交成功！')
}

const resetQuiz = () => {
  quizStarted.value = false
  quizSubmitted.value = false
  generatedQs.value = []
  quizAnswers.value = []
  quizResult.value = { score: 0, totalScore: 0, correctCount: 0, passRate: 0, details: [] }
}

const retryQuiz = () => {
  quizAnswers.value = new Array(generatedQs.value.length).fill(null)
  quizSubmitted.value = false
  quizResult.value = { score: 0, totalScore: 0, correctCount: 0, passRate: 0, details: [] }
}

const getQuizOptionClass = (qIndex, optText) => {
  const q = generatedQs.value[qIndex]
  const optLetter = optText.charAt(0)
  const myAnswer = quizAnswers.value[qIndex]
  if (optLetter === q.answer && optLetter === myAnswer) return 'quiz-opt-correct'
  if (optLetter === q.answer) return 'quiz-opt-correct'
  if (optLetter === myAnswer && optLetter !== q.answer) return 'quiz-opt-wrong'
  return ''
}

const getLearningPath = async () => {
  loadingPath.value = true
  try {
    const res = await aiAPI.learningPath({ studentId: userStore.userInfo?.userId || 4, goal: pathGoal.value })
    learningPath.value = res.data.stages
  } catch (e) {
    console.error('获取学习路径失败:', e)
  } finally {
    loadingPath.value = false
  }
}

watch(activeTab, async (tab) => {
  if (tab === 'graph') {
    try {
      await nextTick()
      // 先销毁旧实例，避免重复初始化警告
      if (chartInstance) { chartInstance.dispose(); chartInstance = null }
      const res = await aiAPI.knowledgeGraph(userStore.userInfo?.userId || 4)
    console.log('知识图谱数据:', res.data)
    console.log('节点数:', res.data.nodes?.length, '边数:', res.data.edges?.length)
    console.log('边数据:', res.data.edges)
    chartInstance = echarts.init(graphChart.value)
    
    // 节点分类映射：后端->0, 数据库->1, 前端->2, 计算机基础->3
    const categoryMap = {
      '后端': 0, '编程开发': 0,  // 编程开发属于后端
      '数据库': 1,
      '前端': 2, '前端开发': 2,  // 前端开发属于前端
      '计算机基础': 3, '数据科学': 3  // 数据科学属于计算机基础
    }
    const nodes = res.data.nodes.map(n => ({
      id: n.id,
      name: n.name,
      category: categoryMap[n.category] ?? 3,
      symbolSize: 30 + (n.mastery - 60) / 40 * 40, // 30-70，差异更明显
      value: n.mastery,
      itemStyle: { borderWidth: 2 }
    }))
    
    // 创建节点名称集合，用于检查有效性
    const nodeNames = new Set(nodes.map(n => n.name))
    // 创建节点ID到名称的映射
    const nodeIdToName = {}
    nodes.forEach(node => {
      nodeIdToName[node.id] = node.name
    })
    console.log('节点名称集合:', nodeNames)
    
    const edges = res.data.edges.map(e => {
      // ECharts graph图需要使用节点名称作为source和target
      const sourceName = nodeIdToName[e.source]
      const targetName = nodeIdToName[e.target]
      console.log('边映射:', e.source, '->', sourceName, ',', e.target, '->', targetName)
      return {
      source: sourceName,
      target: targetName,
      lineStyle: { 
        curveness: 0.3,
        color: '#999',
        width: 2
      },
      // 添加边的标签显示关系类型
      label: {
        show: true,
        formatter: e.relation || '',
        fontSize: 16,
        fontWeight: 'bold',
        color: '#333',
        backgroundColor: 'rgba(255,255,255,0.9)',
        padding: [4, 8],
        borderRadius: 6,
        borderColor: '#ddd',
        borderWidth: 1
      }
    }
    }).filter(edge => {
      // 过滤掉无效的边（source和target必须存在于节点名称集合中）
      const valid = nodeNames.has(edge.source) && nodeNames.has(edge.target)
      console.log('边检查:', edge.source, '->', edge.target, '有效:', valid)
      return valid
    })
    console.log('最终边数:', edges.length, edges)
    console.log('设置图表，节点数:', nodes.length, '边数:', edges.length)
    
    // 创建简化的节点数据（只保留 name 和 category）
    const simpleNodes = nodes.map(n => ({
      name: n.name,
      category: n.category,
      symbolSize: n.symbolSize
    }))
    console.log('简化节点数据:', simpleNodes)
    
    // 创建简化的边数据
    const simpleLinks = edges.map(e => ({
      source: e.source,
      target: e.target
    }))
    console.log('简化边数据:', simpleLinks)
    
    const option = {
      tooltip: {},
      legend: [{ data: ['后端', '数据库', '前端', '计算机基础'] }],
      series: [{
        type: 'graph', 
        layout: 'force', 
        roam: true,
        draggable: true,
        label: { show: true, fontSize: 12 },
        categories: [
          { name: '后端' },
          { name: '数据库' },
          { name: '前端' },
          { name: '计算机基础' }
        ],
        data: simpleNodes, 
        links: simpleLinks,
        force: { repulsion: 500, edgeLength: 150, gravity: 0.1 },
        lineStyle: { color: '#ccc', width: 2, curveness: 0, opacity: 1 },
        emphasis: { focus: 'adjacency', lineStyle: { width: 4 } },
        edgeSymbol: ['none', 'arrow'],
        edgeSymbolSize: [0, 12]
      }]
    }
    chartInstance.setOption(option, true)
    } catch (e) {
      console.error('加载知识图谱失败:', e)
    }
  }
})
</script>

<style scoped>
.chat-container { border: 1px solid #e6e6e6; border-radius: 8px; overflow: hidden; }
.chat-messages { height: 400px; overflow-y: auto; padding: 16px; background: #fafafa; }
.chat-msg { margin-bottom: 16px; display: flex; flex-direction: column; }
.chat-msg.user { align-items: flex-end; }
.chat-msg.ai { align-items: flex-start; }
.chat-msg.user .msg-content { background: #409EFF; color: #fff; }
.chat-msg.ai .msg-content { background: #fff; border: 1px solid #e6e6e6; }
.msg-content { max-width: 70%; padding: 10px 14px; border-radius: 12px; line-height: 1.6; white-space: pre-wrap; }
.chat-msg.ai .msg-content :deep(h1), .chat-msg.ai .msg-content :deep(h2), .chat-msg.ai .msg-content :deep(h3), .chat-msg.ai .msg-content :deep(h4) { margin: 8px 0 4px; font-weight: 600; }
.chat-msg.ai .msg-content :deep(h1) { font-size: 18px; }
.chat-msg.ai .msg-content :deep(h2) { font-size: 16px; }
.chat-msg.ai .msg-content :deep(h3) { font-size: 15px; }
.chat-msg.ai .msg-content :deep(p) { margin: 4px 0; }
.chat-msg.ai .msg-content :deep(ul), .chat-msg.ai .msg-content :deep(ol) { margin: 4px 0; padding-left: 20px; }
.chat-msg.ai .msg-content :deep(li) { margin: 2px 0; }
.chat-msg.ai .msg-content :deep(code) { background: #f0f0f0; padding: 2px 6px; border-radius: 4px; font-family: monospace; font-size: 13px; }
.chat-msg.ai .msg-content :deep(pre) { background: #f5f5f5; padding: 10px; border-radius: 6px; overflow-x: auto; margin: 8px 0; }
.chat-msg.ai .msg-content :deep(pre code) { background: none; padding: 0; }
.chat-msg.ai .msg-content :deep(blockquote) { border-left: 3px solid #409EFF; margin: 8px 0; padding-left: 10px; color: #666; }
.chat-msg.ai .msg-content :deep(table) { border-collapse: collapse; margin: 8px 0; }
.chat-msg.ai .msg-content :deep(th), .chat-msg.ai .msg-content :deep(td) { border: 1px solid #ddd; padding: 6px 10px; }
.chat-msg.ai .msg-content :deep(th) { background: #f5f5f5; }
.msg-time { font-size: 14px; color: #c0c4cc; margin-top: 4px; }
.chat-input { display: flex; padding: 12px; background: #fff; border-top: 1px solid #e6e6e6; }
.typing-cursor { display: inline-block; width: 2px; height: 1em; background: #409EFF; margin-left: 2px; vertical-align: text-bottom; animation: blink 0.8s infinite; }
@keyframes blink { 0%, 100% { opacity: 1; } 50% { opacity: 0; } }

/* ===== AI 自动出题 - 答题模式 ===== */
.quiz-info-bar {
  display: flex; align-items: center; gap: 16px;
  padding: 12px 16px; margin-bottom: 16px;
  background: #f5f7fa; border-radius: 8px; flex-wrap: wrap;
}
.quiz-info-item { font-size: 14px; color: #606266; }
.quiz-question-item {
  padding: 16px 20px; margin-bottom: 12px;
  border: 1px solid #e6e6e6; border-radius: 8px; background: #fff;
}
.quiz-question-header { display: flex; align-items: flex-start; gap: 8px; margin-bottom: 12px; font-weight: 600; }
.quiz-question-index { color: #909399; flex-shrink: 0; }
.quiz-question-text { flex: 1; word-break: break-word; }
.quiz-options { margin-left: 24px; }
.quiz-radio-group { display: flex; flex-direction: column; gap: 8px; align-items: flex-start; }
.quiz-radio-item { margin-right: 0 !important; }
.quiz-options-result p { padding: 8px 16px; margin: 4px 0; border-radius: 6px; }
.quiz-opt-correct { background: #f0f9eb; color: #67c23a; font-weight: 600; }
.quiz-opt-wrong { background: #fef0f0; color: #f56c6c; text-decoration: line-through; }
.quiz-mark-correct { color: #67c23a; font-size: 12px; margin-left: 8px; }
.quiz-mark-wrong { color: #f56c6c; font-size: 12px; margin-left: 8px; }
.quiz-correct { border-color: #67c23a; background: #f0f9eb; }
.quiz-wrong { border-color: #f56c6c; background: #fef0f0; }

/* ===== 学习建议 ===== */
.advice-card { margin-top: 16px; padding: 20px; background: #fff; border-radius: 12px; border: 1px solid #e6e6e6; box-shadow: 0 2px 12px rgba(0,0,0,0.04); }
.advice-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px solid #eee; }
.advice-title { font-size: 18px; font-weight: 600; color: #303133; }
.advice-section { margin-top: 16px; }
.advice-section-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 10px; padding-left: 8px; border-left: 3px solid #409EFF; }
.advice-content { line-height: 1.8; color: #606266; }
.advice-content :deep(h2) { font-size: 16px; font-weight: 600; color: #303133; margin: 12px 0 8px; }
.advice-content :deep(strong) { color: #409EFF; }
.advice-content :deep(ul) { margin: 8px 0; padding-left: 20px; }
.advice-content :deep(li) { margin: 4px 0; }
.advice-list { display: flex; flex-direction: column; gap: 8px; }
.advice-list-item { display: flex; align-items: flex-start; gap: 10px; padding: 10px 12px; background: #f5f7fa; border-radius: 8px; line-height: 1.6; }
.advice-list-num { display: inline-flex; align-items: center; justify-content: center; width: 22px; height: 22px; border-radius: 50%; background: #409EFF; color: #fff; font-size: 12px; font-weight: 600; flex-shrink: 0; margin-top: 1px; }
.advice-list-num--blue { background: #67c23a; }

</style>
