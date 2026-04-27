<template>
  <div class="paper-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>试卷管理</span>
          <div class="header-actions">
            <el-button type="primary" @click="goToGenerate">
              <el-icon><MagicStick /></el-icon>
              自动组卷
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80"></el-table-column>
        <el-table-column prop="paperName" label="试卷名称" min-width="200"></el-table-column>
        <el-table-column prop="totalScore" label="总分" width="100"></el-table-column>
        <el-table-column prop="duration" label="时长(分钟)" width="120"></el-table-column>
        <el-table-column prop="questionCount" label="题目数量" width="100"></el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'info'">
              {{ scope.row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180"></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row)">
              <el-icon><View /></el-icon>
              详情
            </el-button>
            <el-button type="success" link @click="startExam(scope.row)">
              <el-icon><Edit /></el-icon>
              考试
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="fetchData"
        @current-change="fetchData"
        style="margin-top: 20px; justify-content: flex-end; display: flex;"
      />
    </el-card>

    <el-dialog title="试卷详情" v-model="detailVisible" width="800px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="试卷名称">{{ currentPaper?.paperName }}</el-descriptions-item>
        <el-descriptions-item label="总分">{{ currentPaper?.totalScore }}</el-descriptions-item>
        <el-descriptions-item label="考试时长">{{ currentPaper?.duration }} 分钟</el-descriptions-item>
        <el-descriptions-item label="题目数量">{{ currentPaper?.questionCount }}</el-descriptions-item>
        <el-descriptions-item label="创建时间" :span="2">{{ currentPaper?.createTime }}</el-descriptions-item>
      </el-descriptions>

      <el-divider>题目列表</el-divider>

      <div v-for="(question, index) in questions" :key="question.id" class="question-item">
        <div class="question-header">
          <span class="question-index">{{ index + 1 }}.</span>
          <el-tag :type="getQuestionTypeTag(question.questionType)" size="small">
            {{ getQuestionTypeName(question.questionType) }}
          </el-tag>
          <span class="question-difficulty">
            难度: <el-rate v-model="question.difficulty" disabled show-score text-color="#ff9900" score-template="{value}"></el-rate>
          </span>
        </div>
        <div class="question-content">{{ question.content }}</div>
        <div v-if="question.options" class="question-options">
          <div v-for="(opt, idx) in parseOptions(question.options)" :key="idx" class="option-item">
            {{ opt }}
          </div>
        </div>
        <div class="question-answer">
          <span style="color: #67c23a; font-weight: bold;">答案: </span>{{ question.answer }}
        </div>
        <el-divider v-if="index < questions.length - 1"></el-divider>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { View, Edit, MagicStick } from '@element-plus/icons-vue'
import { getPaperPage, getPaperDetail } from '@/api/paper'

const router = useRouter()
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])
const detailVisible = ref(false)
const currentPaper = ref(null)
const questions = ref([])

const questionTypeMap = {
  1: { name: '单选题', tag: 'primary' },
  2: { name: '多选题', tag: 'success' },
  3: { name: '判断题', tag: 'warning' },
  4: { name: '填空题', tag: 'danger' }
}

const getQuestionTypeName = (type) => questionTypeMap[type]?.name || '未知'
const getQuestionTypeTag = (type) => questionTypeMap[type]?.tag || 'info'

const parseOptions = (options) => {
  try {
    return JSON.parse(options)
  } catch {
    return [options]
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getPaperPage({ pageNum: pageNum.value, pageSize: pageSize.value })
    tableData.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})

const goToGenerate = () => {
  router.push('/paper/generate')
}

const viewDetail = async (row) => {
  try {
    const res = await getPaperDetail(row.id)
    currentPaper.value = res.data.paper
    questions.value = res.data.questions || []
    detailVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

const startExam = (row) => {
  router.push(`/exam/${row.id}`)
}
</script>

<style scoped>
.paper-container {
  padding: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.question-item {
  margin-bottom: 15px;
}

.question-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.question-index {
  font-weight: bold;
  color: #303133;
}

.question-difficulty {
  margin-left: auto;
  font-size: 14px;
  color: #909399;
}

.question-content {
  font-size: 15px;
  line-height: 1.8;
  color: #303133;
}

.question-options {
  margin-top: 10px;
  padding-left: 20px;
}

.option-item {
  line-height: 2;
  color: #606266;
}

.question-answer {
  margin-top: 10px;
  font-size: 14px;
  color: #67c23a;
}
</style>
