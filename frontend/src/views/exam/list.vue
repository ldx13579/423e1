<template>
  <div class="exam-list-container">
    <el-card>
      <template #header>
        <span>我的考试</span>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="可参加考试" name="available">
          <el-table :data="paperList" v-loading="paperLoading" stripe style="margin-top: 15px;">
            <el-table-column prop="id" label="ID" width="80"></el-table-column>
            <el-table-column prop="paperName" label="试卷名称" min-width="250"></el-table-column>
            <el-table-column prop="totalScore" label="总分" width="100"></el-table-column>
            <el-table-column prop="duration" label="时长(分钟)" width="120"></el-table-column>
            <el-table-column prop="questionCount" label="题目数量" width="100"></el-table-column>
            <el-table-column prop="createTime" label="创建时间" width="180"></el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="scope">
                <el-button type="primary" link @click="startExam(scope.row)">
                  <el-icon><Edit /></el-icon>
                  参加考试
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          
          <el-empty v-if="paperList.length === 0" description="暂无可用试卷" style="margin-top: 50px;"></el-empty>
        </el-tab-pane>
        
        <el-tab-pane label="考试记录" name="records">
          <el-table :data="recordList" v-loading="recordLoading" stripe style="margin-top: 15px;">
            <el-table-column prop="id" label="ID" width="80"></el-table-column>
            <el-table-column label="试卷名称" min-width="200">
              <template #default="scope">
                {{ paperMap[scope.row.paperId]?.paperName || '未知' }}
              </template>
            </el-table-column>
            <el-table-column prop="startTime" label="开始时间" width="180"></el-table-column>
            <el-table-column prop="endTime" label="结束时间" width="180"></el-table-column>
            <el-table-column prop="totalScore" label="得分" width="100">
              <template #default="scope">
                <span :style="{ color: scope.row.totalScore >= 60 ? '#67c23a' : '#f56c6c' }">
                  {{ scope.row.totalScore }}
                </span>
                <span v-if="paperMap[scope.row.paperId]" style="color: #909399;">
                  /{{ paperMap[scope.row.paperId].totalScore }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="screenSwitchCount" label="切屏次数" width="100">
              <template #default="scope">
                <span :style="{ color: scope.row.screenSwitchCount > 3 ? '#f56c6c' : '#606266' }">
                  {{ scope.row.screenSwitchCount || 0 }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="scope">
                <el-tag :type="getStatusType(scope.row.status)">
                  {{ getStatusName(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="scope">
                <el-button v-if="scope.row.status >= 2" type="primary" link @click="viewResult(scope.row.id)">
                  <el-icon><View /></el-icon>
                  查看结果
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          
          <el-empty v-if="recordList.length === 0" description="暂无考试记录" style="margin-top: 50px;"></el-empty>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Edit, View } from '@element-plus/icons-vue'
import { getPaperPage } from '@/api/paper'
import { getMyRecords } from '@/api/exam'

const router = useRouter()
const activeTab = ref('available')
const paperLoading = ref(false)
const recordLoading = ref(false)
const paperList = ref([])
const recordList = ref([])
const paperMap = ref({})

const statusMap = {
  0: { name: '未开始', type: 'info' },
  1: { name: '考试中', type: 'primary' },
  2: { name: '已提交', type: 'success' },
  3: { name: '已阅卷', type: 'success' }
}

const getStatusName = (status) => statusMap[status]?.name || '未知'
const getStatusType = (status) => statusMap[status]?.type || 'info'

const fetchPapers = async () => {
  paperLoading.value = true
  try {
    const res = await getPaperPage({ pageNum: 1, pageSize: 100 })
    paperList.value = res.data.records || []
  } catch (error) {
    console.error(error)
  } finally {
    paperLoading.value = false
  }
}

const fetchRecords = async () => {
  recordLoading.value = true
  try {
    const res = await getMyRecords()
    recordList.value = res.data.records || []
    paperMap.value = res.data.paperMap || {}
  } catch (error) {
    console.error(error)
  } finally {
    recordLoading.value = false
  }
}

onMounted(() => {
  fetchPapers()
  fetchRecords()
})

const startExam = (row) => {
  router.push(`/exam/${row.id}`)
}

const viewResult = (recordId) => {
  router.push(`/exam/result/${recordId}`)
}
</script>

<style scoped>
.exam-list-container {
  padding: 0;
}
</style>
