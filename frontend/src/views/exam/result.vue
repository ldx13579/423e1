<template>
  <div class="exam-result-container">
    <el-card>
      <template #header>
        <div class="header-title">
          <span>考试结果</span>
          <el-tag :type="score >= 60 ? 'success' : 'danger'" size="large">
            {{ score >= 60 ? '及格' : '不及格' }}
          </el-tag>
        </div>
      </template>

      <el-row :gutter="20" style="margin-bottom: 30px;">
        <el-col :span="8">
          <div class="score-card">
            <div class="score-label">总得分</div>
            <div class="score-value" :class="{ 'pass': score >= 60, 'fail': score < 60 }">
              {{ score }}
            </div>
            <div class="score-total">/ {{ totalScore }}</div>
          </div>
        </el-col>
        <el-col :span="8">
          <div class="info-card">
            <div class="info-item">
              <span class="info-label">试卷名称</span>
              <span class="info-value">{{ paperName }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">开始时间</span>
              <span class="info-value">{{ record?.startTime }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">结束时间</span>
              <span class="info-value">{{ record?.endTime }}</span>
            </div>
          </div>
        </el-col>
        <el-col :span="8">
          <div class="info-card">
            <div class="info-item">
              <span class="info-label">客观题得分</span>
              <span class="info-value highlight">{{ record?.objectiveScore || 0 }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">主观题得分</span>
              <span class="info-value highlight">{{ record?.subjectiveScore || 0 }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">切屏次数</span>
              <span class="info-value" :class="{'warning': (record?.screenSwitchCount || 0) > 3}">
                {{ record?.screenSwitchCount || 0 }}
              </span>
            </div>
          </div>
        </el-col>
      </el-row>

      <el-divider>答题详情</el-divider>

      <div v-for="(item, index) in answerList" :key="item.id" class="answer-item">
        <div class="answer-header">
          <span class="answer-index">{{ index + 1 }}.</span>
          <el-tag :type="getQuestionTypeTag(item.question?.questionType)" size="small">
            {{ getQuestionTypeName(item.question?.questionType) }}
          </el-tag>
          <el-tag v-if="item.isCorrect === 1" type="success" size="small">
            正确
          </el-tag>
          <el-tag v-else-if="item.isCorrect === 0 && item.question?.questionType !== 5" type="danger" size="small">
            错误
          </el-tag>
          <el-tag v-else type="info" size="small">
            待批阅
          </el-tag>
        </div>

        <div class="answer-content">
          <div class="question-text">{{ item.question?.content }}</div>
          
          <div v-if="item.question?.options" class="question-options">
            <div v-for="(opt, idx) in parseOptions(item.question?.options)" :key="idx" class="option-item">
              {{ opt }}
            </div>
          </div>

          <div class="answer-compare">
            <div class="compare-item">
              <span class="compare-label">你的答案:</span>
              <span class="compare-value student">{{ item.studentAnswer || '(未作答)' }}</span>
            </div>
            <div class="compare-item">
              <span class="compare-label">正确答案:</span>
              <span class="compare-value correct">{{ item.question?.answer }}</span>
            </div>
            <div class="compare-item">
              <span class="compare-label">得分:</span>
              <span class="compare-value score">{{ item.score || 0 }} 分</span>
            </div>
          </div>

          <div v-if="item.question?.analysis" class="answer-analysis">
            <span style="font-weight: bold; color: #409eff;">解析: </span>
            {{ item.question?.analysis }}
          </div>
        </div>
      </div>

      <div style="margin-top: 30px; text-align: center;">
        <el-button type="primary" @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
          返回
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { getRecordDetail, getRecordAnswers } from '@/api/exam'
import { getPaperDetail } from '@/api/paper'

const route = useRoute()
const router = useRouter()
const recordId = computed(() => route.params.recordId)

const record = ref(null)
const paper = ref(null)
const questions = ref([])
const answers = ref([])

const paperName = computed(() => paper.value?.paperName || '未知')
const score = computed(() => record.value?.totalScore || 0)
const totalScore = computed(() => paper.value?.totalScore || 100)

const answerList = computed(() => {
  const questionMap = {}
  questions.value.forEach(q => {
    questionMap[q.id] = q
  })
  return answers.value.map(a => ({
    ...a,
    question: questionMap[a.questionId]
  })).filter(a => a.question)
})

const questionTypeMap = {
  1: { name: '单选题', tag: 'primary' },
  2: { name: '多选题', tag: 'success' },
  3: { name: '判断题', tag: 'warning' },
  4: { name: '填空题', tag: 'danger' },
  5: { name: '主观题', tag: 'info' }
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

const fetchData = async () => {
  try {
    const [recordRes, answerRes] = await Promise.all([
      getRecordDetail(recordId.value),
      getRecordAnswers(recordId.value)
    ])
    
    record.value = recordRes.data
    answers.value = answerRes.data || []
    
    if (record.value?.paperId) {
      const paperRes = await getPaperDetail(record.value.paperId)
      paper.value = paperRes.data.paper
      questions.value = paperRes.data.questions || []
    }
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  fetchData()
})

const goBack = () => {
  router.push('/exam/list')
}
</script>

<style scoped>
.exam-result-container {
  padding: 0;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 15px;
}

.score-card {
  text-align: center;
  padding: 30px;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  border-radius: 10px;
}

.score-label {
  font-size: 14px;
  color: #606266;
  margin-bottom: 10px;
}

.score-value {
  font-size: 48px;
  font-weight: bold;
}

.score-value.pass {
  color: #67c23a;
}

.score-value.fail {
  color: #f56c6c;
}

.score-total {
  font-size: 16px;
  color: #909399;
}

.info-card {
  padding: 20px;
  background: #f5f7fa;
  border-radius: 10px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  margin-bottom: 15px;
  font-size: 14px;
}

.info-item:last-child {
  margin-bottom: 0;
}

.info-label {
  color: #909399;
}

.info-value {
  color: #303133;
  font-weight: 500;
}

.info-value.highlight {
  color: #409eff;
  font-size: 16px;
}

.info-value.warning {
  color: #f56c6c;
}

.answer-item {
  margin-bottom: 30px;
  padding: 20px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.answer-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
}

.answer-index {
  font-weight: bold;
  color: #303133;
}

.answer-content {
  color: #303133;
}

.question-text {
  font-size: 15px;
  line-height: 1.8;
  margin-bottom: 15px;
}

.question-options {
  padding-left: 20px;
  margin-bottom: 15px;
}

.option-item {
  line-height: 2;
  color: #606266;
}

.answer-compare {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 8px;
  margin-bottom: 15px;
}

.compare-item {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}

.compare-item:last-child {
  margin-bottom: 0;
}

.compare-label {
  color: #909399;
  width: 80px;
}

.compare-value {
  font-weight: 500;
}

.compare-value.student {
  color: #e6a23c;
}

.compare-value.correct {
  color: #67c23a;
}

.compare-value.score {
  color: #409eff;
  font-size: 16px;
}

.answer-analysis {
  padding: 10px 15px;
  background: #ecf5ff;
  border-radius: 4px;
  font-size: 14px;
  line-height: 1.8;
  color: #606266;
}
</style>
