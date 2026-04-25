<template>
  <div class="question-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>题库管理</span>
          <div class="header-actions">
            <el-button type="primary" @click="handleExportTemplate">
              <el-icon><Download /></el-icon>
              下载模板
            </el-button>
            <el-upload
              :show-file-list="false"
              :on-change="handleImport"
              :auto-upload="false"
              accept=".xlsx,.xls"
            >
              <el-button type="success">
                <el-icon><Upload /></el-icon>
                导入题目
              </el-button>
            </el-upload>
            <el-button type="primary" @click="handleAdd">
              <el-icon><Plus /></el-icon>
              新增题目
            </el-button>
          </div>
        </div>
      </template>

      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="题目类型">
          <el-select v-model="searchForm.questionType" placeholder="请选择" clearable>
            <el-option label="单选题" :value="1"></el-option>
            <el-option label="多选题" :value="2"></el-option>
            <el-option label="判断题" :value="3"></el-option>
            <el-option label="填空题" :value="4"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="知识点">
          <el-input v-model="searchForm.knowledgePoint" placeholder="请输入" clearable></el-input>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="searchForm.difficulty" placeholder="请选择" clearable>
            <el-option label="简单" :value="1"></el-option>
            <el-option label="较易" :value="2"></el-option>
            <el-option label="一般" :value="3"></el-option>
            <el-option label="较难" :value="4"></el-option>
            <el-option label="困难" :value="5"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80"></el-table-column>
        <el-table-column prop="questionType" label="类型" width="100">
          <template #default="scope">
            <el-tag :type="getQuestionTypeTag(scope.row.questionType)">
              {{ getQuestionTypeName(scope.row.questionType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="题目内容" min-width="300" show-overflow-tooltip></el-table-column>
        <el-table-column prop="answer" label="答案" width="120" show-overflow-tooltip></el-table-column>
        <el-table-column prop="difficulty" label="难度" width="80">
          <template #default="scope">
            <el-rate v-model="scope.row.difficulty" disabled show-score text-color="#ff9900" score-template="{value}"></el-rate>
          </template>
        </el-table-column>
        <el-table-column prop="knowledgePoint" label="知识点" width="120" show-overflow-tooltip></el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180"></el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="handleEdit(scope.row)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button type="danger" link @click="handleDelete(scope.row)">
              <el-icon><Delete /></el-icon>
              删除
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

    <el-dialog
      :title="dialogTitle"
      v-model="dialogVisible"
      width="700px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="题目类型" prop="questionType">
          <el-select v-model="form.questionType" placeholder="请选择" style="width: 100%">
            <el-option label="单选题" :value="1"></el-option>
            <el-option label="多选题" :value="2"></el-option>
            <el-option label="判断题" :value="3"></el-option>
            <el-option label="填空题" :value="4"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="题目内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="3" placeholder="请输入题目内容"></el-input>
        </el-form-item>
        <el-form-item label="选项" v-if="form.questionType === 1 || form.questionType === 2">
          <el-input v-model="optionsText" type="textarea" :rows="4" placeholder="请输入选项，每行一个，格式：A.选项内容"></el-input>
          <div style="color: #909399; font-size: 12px; margin-top: 5px;">
            提示：每行一个选项，例如：<br>
            A.选项1<br>
            B.选项2<br>
            C.选项3
          </div>
        </el-form-item>
        <el-form-item label="答案" prop="answer">
          <el-input v-model="form.answer" placeholder="请输入答案"></el-input>
          <div style="color: #909399; font-size: 12px; margin-top: 5px;">
            <span v-if="form.questionType === 1">单选：如 A</span>
            <span v-if="form.questionType === 2">多选：如 ABC</span>
            <span v-if="form.questionType === 3">判断：对 或 错</span>
            <span v-if="form.questionType === 4">填空：答案内容（多个答案用|分隔）</span>
          </div>
        </el-form-item>
        <el-form-item label="解析">
          <el-input v-model="form.analysis" type="textarea" :rows="2" placeholder="请输入解析"></el-input>
        </el-form-item>
        <el-form-item label="难度" prop="difficulty">
          <el-rate v-model="form.difficulty" show-score text-color="#ff9900" score-template="{value}"></el-rate>
        </el-form-item>
        <el-form-item label="知识点">
          <el-input v-model="form.knowledgePoint" placeholder="请输入知识点"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Download,
  Upload,
  Plus,
  Search,
  Refresh,
  Edit,
  Delete
} from '@element-plus/icons-vue'
import {
  getQuestionPage,
  addQuestion,
  updateQuestion,
  deleteQuestion,
  importQuestion,
  exportTemplate
} from '@/api/question'

const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const formRef = ref(null)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])
const optionsText = ref('')

const searchForm = reactive({
  questionType: null,
  knowledgePoint: '',
  difficulty: null
})

const form = reactive({
  id: null,
  questionType: 1,
  content: '',
  options: '',
  answer: '',
  analysis: '',
  difficulty: 1,
  knowledgePoint: ''
})

const rules = {
  questionType: [{ required: true, message: '请选择题型', trigger: 'change' }],
  content: [{ required: true, message: '请输入题目内容', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入答案', trigger: 'blur' }]
}

const isEdit = computed(() => !!form.id)
const dialogTitle = computed(() => isEdit.value ? '编辑题目' : '新增题目')

const questionTypeMap = {
  1: { name: '单选题', tag: 'primary' },
  2: { name: '多选题', tag: 'success' },
  3: { name: '判断题', tag: 'warning' },
  4: { name: '填空题', tag: 'danger' }
}

const getQuestionTypeName = (type) => questionTypeMap[type]?.name || '未知'
const getQuestionTypeTag = (type) => questionTypeMap[type]?.tag || 'info'

const fetchData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      ...searchForm
    }
    const res = await getQuestionPage(params)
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

const handleSearch = () => {
  pageNum.value = 1
  fetchData()
}

const handleReset = () => {
  searchForm.questionType = null
  searchForm.knowledgePoint = ''
  searchForm.difficulty = null
  handleSearch()
}

const handleAdd = () => {
  form.id = null
  form.questionType = 1
  form.content = ''
  form.options = ''
  form.answer = ''
  form.analysis = ''
  form.difficulty = 1
  form.knowledgePoint = ''
  optionsText.value = ''
  dialogVisible.value = true
}

const handleEdit = (row) => {
  form.id = row.id
  form.questionType = row.questionType
  form.content = row.content
  form.options = row.options
  form.answer = row.answer
  form.analysis = row.analysis
  form.difficulty = row.difficulty
  form.knowledgePoint = row.knowledgePoint
  
  if (row.options) {
    try {
      const opts = JSON.parse(row.options)
      optionsText.value = opts.join('\n')
    } catch {
      optionsText.value = row.options
    }
  } else {
    optionsText.value = ''
  }
  
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该题目吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteQuestion(row.id)
    ElMessage.success('删除成功')
    fetchData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    
    if (form.questionType === 1 || form.questionType === 2) {
      if (optionsText.value.trim()) {
        const options = optionsText.value.trim().split('\n').filter(opt => opt.trim())
        form.options = JSON.stringify(options)
      } else {
        form.options = ''
      }
    } else {
      form.options = ''
    }

    submitLoading.value = true
    if (isEdit.value) {
      await updateQuestion(form)
      ElMessage.success('更新成功')
    } else {
      const user = JSON.parse(localStorage.getItem('user') || '{}')
      await addQuestion({ ...form, creatorId: user.id })
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    fetchData()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

const handleExportTemplate = () => {
  exportTemplate()
}

const handleImport = async (file) => {
  try {
    loading.value = true
    await importQuestion(file.raw)
    ElMessage.success('导入成功')
    fetchData()
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.question-container {
  padding: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.search-form {
  margin-bottom: 20px;
}
</style>
