<template>
  <div class="dashboard-container">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.questionCount }}</div>
              <div class="stat-label">题目总数</div>
            </div>
            <div class="stat-icon question-icon">
              <el-icon><Collection /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.paperCount }}</div>
              <div class="stat-label">试卷总数</div>
            </div>
            <div class="stat-icon paper-icon">
              <el-icon><DocumentCopy /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.examCount }}</div>
              <div class="stat-label">考试次数</div>
            </div>
            <div class="stat-icon exam-icon">
              <el-icon><EditPen /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.avgScore }}</div>
              <div class="stat-label">平均分数</div>
            </div>
            <div class="stat-icon score-icon">
              <el-icon><Trophy /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <span>快速入口</span>
          </template>
          <div class="quick-actions">
            <router-link to="/paper/generate" v-if="isTeacherOrAdmin">
              <el-button type="primary" size="large">
                <el-icon><MagicStick /></el-icon>
                自动组卷
              </el-button>
            </router-link>
            <router-link to="/question" v-if="isTeacherOrAdmin">
              <el-button type="success" size="large">
                <el-icon><Plus /></el-icon>
                题库管理
              </el-button>
            </router-link>
            <router-link to="/exam/list">
              <el-button type="warning" size="large">
                <el-icon><Edit /></el-icon>
                我的考试
              </el-button>
            </router-link>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <span>题型分布</span>
          </template>
          <div class="type-distribution">
            <div class="type-item">
              <span class="type-label">单选题</span>
              <el-progress :percentage="typePercent.single" :color="'#409eff'" />
            </div>
            <div class="type-item">
              <span class="type-label">多选题</span>
              <el-progress :percentage="typePercent.multi" :color="'#67c23a'" />
            </div>
            <div class="type-item">
              <span class="type-label">判断题</span>
              <el-progress :percentage="typePercent.judge" :color="'#e6a23c'" />
            </div>
            <div class="type-item">
              <span class="type-label">填空题</span>
              <el-progress :percentage="typePercent.fill" :color="'#f56c6c'" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  Collection,
  DocumentCopy,
  EditPen,
  Trophy,
  MagicStick,
  Plus,
  Edit
} from '@element-plus/icons-vue'
import { getQuestionPage } from '@/api/question'
import { getPaperPage } from '@/api/paper'
import { getMyRecords } from '@/api/exam'

const stats = ref({
  questionCount: 0,
  paperCount: 0,
  examCount: 0,
  avgScore: 0
})

const typePercent = ref({
  single: 0,
  multi: 0,
  judge: 0,
  fill: 0
})

const isTeacherOrAdmin = computed(() => {
  const role = localStorage.getItem('role')
  if (role) {
    const roleData = JSON.parse(role)
    return roleData.roleCode === 'TEACHER' || roleData.roleCode === 'ADMIN'
  }
  return false
})

onMounted(async () => {
  try {
    const [questionRes, paperRes, examRes] = await Promise.all([
      getQuestionPage({ pageNum: 1, pageSize: 1000 }),
      getPaperPage({ pageNum: 1, pageSize: 1000 }),
      getMyRecords()
    ])

    stats.value.questionCount = questionRes.data.total || 0
    stats.value.paperCount = paperRes.data.total || 0
    stats.value.examCount = examRes.data.records?.length || 0

    const records = examRes.data.records || []
    if (records.length > 0) {
      const totalScore = records.reduce((sum, r) => sum + (r.totalScore || 0), 0)
      stats.value.avgScore = Math.round(totalScore / records.length)
    }

    const questions = questionRes.data.records || []
    let single = 0, multi = 0, judge = 0, fill = 0
    questions.forEach(q => {
      if (q.questionType === 1) single++
      else if (q.questionType === 2) multi++
      else if (q.questionType === 3) judge++
      else if (q.questionType === 4) fill++
    })
    const total = single + multi + judge + fill || 1
    typePercent.value = {
      single: Math.round((single / total) * 100),
      multi: Math.round((multi / total) * 100),
      judge: Math.round((judge / total) * 100),
      fill: Math.round((fill / total) * 100)
    }
  } catch (error) {
    console.error(error)
  }
})
</script>

<style scoped>
.dashboard-container {
  padding: 0;
}

.stat-card {
  cursor: pointer;
}

.stat-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-info {
  text-align: left;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #333;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 8px;
}

.stat-icon {
  width: 80px;
  height: 80px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36px;
  color: #fff;
}

.question-icon {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.paper-icon {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.exam-icon {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.score-icon {
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
}

.quick-actions {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.quick-actions .el-button {
  height: 50px;
  padding: 0 30px;
}

.type-distribution {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.type-item {
  display: flex;
  align-items: center;
  gap: 15px;
}

.type-label {
  width: 60px;
  font-size: 14px;
  color: #606266;
}
</style>
