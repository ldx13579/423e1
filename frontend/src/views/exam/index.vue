<template>
  <div class="exam-container">
    <div class="exam-header">
      <div class="exam-title">{{ paperName }}</div>
      <div class="exam-timer" :class="{ 'time-warning': remainingSeconds < 300 }">
        <el-icon><Timer /></el-icon>
        <span class="time-label">剩余时间: </span>
        <span class="time-value">{{ formatTime(remainingSeconds) }}</span>
      </div>
      <div class="exam-actions">
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          交卷
        </el-button>
      </div>
    </div>

    <div class="exam-body">
      <div class="exam-sidebar">
        <div class="sidebar-title">答题卡</div>
        <div class="answer-card">
          <div
            v-for="(q, index) in questions"
            :key="q.id"
            class="answer-item"
            :class="{
              'answered': getAnswer(q.id),
              'current': currentIndex === index,
              'marked': markedQuestions.includes(index)
            }"
            @click="goToQuestion(index)"
          >
            <span class="item-num">{{ index + 1 }}</span>
            <el-icon v-if="markedQuestions.includes(index)" class="mark-icon"><Flag /></el-icon>
          </div>
        </div>
        <div class="sidebar-stats">
          <span class="stat-item answered">
            <span class="stat-dot"></span>
            已答 {{ answeredCount }}
          </span>
          <span class="stat-item unanswered">
            <span class="stat-dot"></span>
            未答 {{ unansweredCount }}
          </span>
        </div>
      </div>

      <div class="exam-content">
        <div v-if="questions.length === 0" class="empty-question">
          <el-empty description="暂无题目"></el-empty>
        </div>
        <div v-else class="question-wrapper">
          <div class="question-info">
            <span class="question-type">
              <el-tag :type="getQuestionTypeTag(currentQuestion?.questionType)" size="large">
                {{ getQuestionTypeName(currentQuestion?.questionType) }}
              </el-tag>
            </span>
            <span class="question-num">第 {{ currentIndex + 1 }} 题 / 共 {{ questions.length }} 题</span>
            <el-button type="text" @click="toggleMark">
              <el-icon v-if="markedQuestions.includes(currentIndex)"><StarFilled /></el-icon>
              <el-icon v-else><Star /></el-icon>
              {{ markedQuestions.includes(currentIndex) ? '取消标记' : '标记本题' }}
            </el-button>
          </div>

          <div class="question-content">
            <div class="question-text">{{ currentQuestion?.content }}</div>

            <div v-if="currentQuestion?.questionType === 1 || currentQuestion?.questionType === 2" class="question-options">
              <el-radio-group
                v-if="currentQuestion?.questionType === 1"
                v-model="currentAnswer"
                @change="handleAnswerChange"
              >
                <div v-for="(opt, idx) in parseOptions(currentQuestion?.options)" :key="idx" class="option-row">
                  <el-radio :label="getOptionLabel(idx)">{{ opt }}</el-radio>
                </div>
              </el-radio-group>
              <el-checkbox-group
                v-else
                v-model="currentAnswerArray"
                @change="handleCheckboxChange"
              >
                <div v-for="(opt, idx) in parseOptions(currentQuestion?.options)" :key="idx" class="option-row">
                  <el-checkbox :label="getOptionLabel(idx)">{{ opt }}</el-checkbox>
                </div>
              </el-checkbox-group>
            </div>

            <div v-if="currentQuestion?.questionType === 3" class="question-judge">
              <el-radio-group v-model="currentAnswer" @change="handleAnswerChange">
                <el-radio label="对">对</el-radio>
                <el-radio label="错">错</el-radio>
              </el-radio-group>
            </div>

            <div v-if="currentQuestion?.questionType === 4" class="question-fill">
              <el-input
                v-model="currentAnswer"
                type="textarea"
                :rows="3"
                placeholder="请输入答案"
                @change="handleAnswerChange"
              ></el-input>
              <div style="color: #909399; font-size: 12px; margin-top: 5px;">
                提示：多个答案用 | 分隔，如：答案1|答案2
              </div>
            </div>
          </div>

          <div class="question-nav">
            <el-button :disabled="currentIndex === 0" @click="prevQuestion">
              <el-icon><ArrowLeft /></el-icon>
              上一题
            </el-button>
            <el-button type="primary" :disabled="currentIndex === questions.length - 1" @click="nextQuestion">
              下一题
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog
      title="交卷确认"
      v-model="submitDialogVisible"
      width="400px"
    >
      <div class="submit-content">
        <p>您确定要提交试卷吗？</p>
        <p>已答: <span style="color: #67c23a; font-weight: bold;">{{ answeredCount }}</span> 题</p>
        <p>未答: <span style="color: #f56c6c; font-weight: bold;">{{ unansweredCount }}</span> 题</p>
        <p v-if="unansweredCount > 0" style="color: #e6a23c;">
          还有 {{ unansweredCount }} 题未作答，确定要提交吗？
        </p>
      </div>
      <template #footer>
        <el-button @click="submitDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSubmit" :loading="submitting">确认交卷</el-button>
      </template>
    </el-dialog>

    <el-dialog
      title="切屏提醒"
      v-model="warningVisible"
      width="400px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
    >
      <div class="warning-content">
        <el-icon style="font-size: 48px; color: #e6a23c;"><WarningFilled /></el-icon>
        <p style="font-size: 16px; margin-top: 15px;">检测到您离开考试页面！</p>
        <p style="color: #909399;">当前切屏次数: {{ screenSwitchCount }}</p>
        <p style="color: #f56c6c;">多次切屏将被记录为作弊行为</p>
      </div>
      <template #footer>
        <el-button type="primary" @click="warningVisible = false">我知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Timer,
  Flag,
  Star,
  StarFilled,
  ArrowLeft,
  ArrowRight,
  WarningFilled
} from '@element-plus/icons-vue'
import { getShuffledQuestions } from '@/api/paper'
import { startExam, saveAnswer, submitExam, reportScreenSwitch } from '@/api/exam'

const route = useRoute()
const router = useRouter()
const paperId = computed(() => route.params.paperId)

const questions = ref([])
const currentIndex = ref(0)
const answers = ref({})
const markedQuestions = ref([])
const remainingSeconds = ref(0)
const paperName = ref('在线考试')
const recordId = ref(null)
const timer = ref(null)
const submitting = ref(false)
const submitDialogVisible = ref(false)
const warningVisible = ref(false)
const screenSwitchCount = ref(0)
const hasWarned = ref(false)

const currentQuestion = computed(() => questions.value[currentIndex.value])

const currentAnswer = computed({
  get: () => {
    const q = currentQuestion.value
    return q ? answers.value[q.id] || '' : ''
  },
  set: (val) => {
    const q = currentQuestion.value
    if (q) {
      answers.value[q.id] = val
    }
  }
})

const currentAnswerArray = computed({
  get: () => {
    const val = currentAnswer.value
    return val ? val.split('') : []
  },
  set: (arr) => {
    currentAnswer.value = arr.join('')
  }
})

const answeredCount = computed(() => {
  return Object.values(answers.value).filter(v => v && v.toString().trim()).length
})

const unansweredCount = computed(() => questions.value.length - answeredCount.value)

const questionTypeMap = {
  1: { name: '单选题', tag: 'primary' },
  2: { name: '多选题', tag: 'success' },
  3: { name: '判断题', tag: 'warning' },
  4: { name: '填空题', tag: 'danger' }
}

const getQuestionTypeName = (type) => questionTypeMap[type]?.name || '未知'
const getQuestionTypeTag = (type) => questionTypeMap[type]?.tag || 'info'

const parseOptions = (options) => {
  if (!options) return []
  try {
    return JSON.parse(options)
  } catch {
    return [options]
  }
}

const getOptionLabel = (index) => String.fromCharCode(65 + index)

const formatTime = (seconds) => {
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const secs = seconds % 60
  if (hours > 0) {
    return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
  }
  return `${String(minutes).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
}

const getAnswer = (questionId) => {
  const answer = answers.value[questionId]
  return answer && answer.toString().trim()
}

const goToQuestion = (index) => {
  currentIndex.value = index
}

const prevQuestion = () => {
  if (currentIndex.value > 0) {
    currentIndex.value--
  }
}

const nextQuestion = () => {
  if (currentIndex.value < questions.value.length - 1) {
    currentIndex.value++
  }
}

const toggleMark = () => {
  const idx = currentIndex.value
  if (markedQuestions.value.includes(idx)) {
    markedQuestions.value = markedQuestions.value.filter(i => i !== idx)
  } else {
    markedQuestions.value.push(idx)
  }
}

const handleAnswerChange = async () => {
  if (currentQuestion.value && recordId.value) {
    try {
      await saveAnswer({
        recordId: recordId.value,
        questionId: currentQuestion.value.id,
        studentAnswer: currentAnswer.value
      })
    } catch (error) {
      console.error('保存答案失败:', error)
    }
  }
}

const handleCheckboxChange = () => {
  handleAnswerChange()
}

const handleSubmit = () => {
  submitDialogVisible.value = true
}

const confirmSubmit = async () => {
  try {
    submitting.value = true
    const res = await submitExam(recordId.value)
    ElMessage.success('交卷成功')
    submitDialogVisible.value = false
    if (timer.value) {
      clearInterval(timer.value)
    }
    router.push(`/exam/result/${recordId.value}`)
  } catch (error) {
    console.error(error)
  } finally {
    submitting.value = false
  }
}

const handleVisibilityChange = async () => {
  if (document.hidden && recordId.value) {
    screenSwitchCount.value++
    try {
      await reportScreenSwitch(recordId.value)
    } catch (error) {
      console.error(error)
    }
    if (!hasWarned.value) {
      warningVisible.value = true
      hasWarned.value = true
    }
  }
}

const initExam = async () => {
  try {
    const [questionRes, examRes] = await Promise.all([
      getShuffledQuestions(paperId.value),
      startExam(paperId.value)
    ])
    
    questions.value = questionRes.data || []
    recordId.value = examRes.data.id
    
    if (examRes.data.startTime) {
      remainingSeconds.value = 60 * 60
    }
    
    timer.value = setInterval(() => {
      if (remainingSeconds.value > 0) {
        remainingSeconds.value--
      } else {
        clearInterval(timer.value)
        ElMessage.warning('考试时间到，自动交卷')
        confirmSubmit()
      }
    }, 1000)
    
    document.addEventListener('visibilitychange', handleVisibilityChange)
  } catch (error) {
    ElMessage.error('初始化考试失败')
    console.error(error)
  }
}

onMounted(() => {
  initExam()
})

onUnmounted(() => {
  if (timer.value) {
    clearInterval(timer.value)
  }
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})
</script>

<style scoped>
.exam-container {
  min-height: 100vh;
  background-color: #f5f7fa;
  display: flex;
  flex-direction: column;
}

.exam-header {
  height: 60px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 30px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.exam-title {
  font-size: 18px;
  font-weight: bold;
  color: #fff;
}

.exam-timer {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.2);
  padding: 8px 20px;
  border-radius: 20px;
  color: #fff;
  font-size: 16px;
}

.exam-timer .el-icon {
  margin-right: 8px;
}

.time-value {
  font-weight: bold;
  font-size: 18px;
  margin-left: 5px;
}

.time-warning {
  background: rgba(245, 108, 108, 0.9);
  animation: pulse 1s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

.exam-body {
  flex: 1;
  display: flex;
  padding: 20px;
  gap: 20px;
}

.exam-sidebar {
  width: 280px;
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.sidebar-title {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 20px;
  text-align: center;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
}

.answer-card {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
  margin-bottom: 20px;
}

.answer-item {
  width: 40px;
  height: 40px;
  border: 2px solid #dcdfe6;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  position: relative;
  transition: all 0.3s;
}

.answer-item:hover {
  border-color: #409eff;
}

.answer-item.current {
  border-color: #409eff;
  background: #ecf5ff;
  color: #409eff;
}

.answer-item.answered {
  background: #67c23a;
  border-color: #67c23a;
  color: #fff;
}

.answer-item.marked {
  border-color: #e6a23c;
}

.mark-icon {
  position: absolute;
  top: -5px;
  right: -5px;
  font-size: 14px;
  color: #e6a23c;
}

.sidebar-stats {
  display: flex;
  justify-content: space-around;
  padding-top: 15px;
  border-top: 1px solid #ebeef5;
}

.stat-item {
  display: flex;
  align-items: center;
  font-size: 14px;
  color: #606266;
}

.stat-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  margin-right: 5px;
}

.stat-item.answered .stat-dot {
  background: #67c23a;
}

.stat-item.unanswered .stat-dot {
  background: #dcdfe6;
}

.exam-content {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 30px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  overflow-y: auto;
}

.question-info {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
}

.question-num {
  margin-left: 15px;
  color: #909399;
  font-size: 14px;
}

.question-content {
  margin-bottom: 30px;
}

.question-text {
  font-size: 16px;
  line-height: 2;
  color: #303133;
  margin-bottom: 20px;
}

.question-options {
  padding-left: 20px;
}

.option-row {
  margin-bottom: 15px;
  font-size: 15px;
}

.question-judge {
  padding-left: 20px;
}

.question-judge .el-radio {
  margin-right: 30px;
  font-size: 16px;
}

.question-fill {
  padding-left: 20px;
}

.question-nav {
  display: flex;
  justify-content: space-between;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

.empty-question {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 400px;
}

.submit-content,
.warning-content {
  text-align: center;
  padding: 20px;
}

.submit-content p,
.warning-content p {
  margin-bottom: 10px;
  font-size: 15px;
}
</style>
