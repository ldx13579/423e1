<template>
  <div class="question-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>题库管理</span>
          <div class="header-actions">
            <el-button type="warning" @click="handleOpenTagManage" v-if="isAdminOrTeacher">
              <el-icon><Collection /></el-icon>
              标签管理
            </el-button>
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
          <el-select v-model="searchForm.questionType" placeholder="请选择" clearable style="width: 120px;">
            <el-option label="单选题" :value="1"></el-option>
            <el-option label="多选题" :value="2"></el-option>
            <el-option label="判断题" :value="3"></el-option>
            <el-option label="填空题" :value="4"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="知识点标签">
          <el-select v-model="searchForm.tagIds" multiple placeholder="请选择" clearable style="width: 200px;">
            <el-option v-for="tag in allTags" :key="tag.id" :label="tag.tagName" :value="tag.id"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="searchForm.auditStatus" placeholder="请选择" clearable style="width: 120px;">
            <el-option label="待审核" :value="0"></el-option>
            <el-option label="已通过" :value="1"></el-option>
            <el-option label="已拒绝" :value="2"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="searchForm.difficulty" placeholder="请选择" clearable style="width: 100px;">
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

      <div class="table-toolbar" v-if="isAdmin">
        <el-checkbox v-model="selectAll" @change="handleSelectAll" :indeterminate="isIndeterminate">
          全选
        </el-checkbox>
        <el-button type="success" size="small" @click="handleBatchAudit(1)" :disabled="selectedIds.length === 0">
          批量通过
        </el-button>
        <el-button type="danger" size="small" @click="handleBatchAudit(2)" :disabled="selectedIds.length === 0">
          批量拒绝
        </el-button>
      </div>

      <el-table :data="tableData" v-loading="loading" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" v-if="isAdmin"></el-table-column>
        <el-table-column prop="id" label="ID" width="80"></el-table-column>
        <el-table-column prop="questionType" label="类型" width="100">
          <template #default="scope">
            <el-tag :type="getQuestionTypeTag(scope.row.questionType)">
              {{ getQuestionTypeName(scope.row.questionType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="题目内容" min-width="250" show-overflow-tooltip></el-table-column>
        <el-table-column prop="answer" label="答案" width="80" show-overflow-tooltip></el-table-column>
        <el-table-column prop="difficulty" label="难度" width="80">
          <template #default="scope">
            <el-rate v-model="scope.row.difficulty" disabled show-score text-color="#ff9900" score-template="{value}"></el-rate>
          </template>
        </el-table-column>
        <el-table-column prop="auditStatus" label="审核状态" width="100">
          <template #default="scope">
            <el-tag :type="getAuditStatusTag(scope.row.auditStatus)">
              {{ getAuditStatusName(scope.row.auditStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160"></el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="handleViewHistory(scope.row)">
              <el-icon><Clock /></el-icon>
              历史
            </el-button>
            <el-button type="primary" link @click="handleEdit(scope.row)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button v-if="isAdmin && scope.row.auditStatus === 0" type="success" link @click="handleAudit(scope.row, 1)">
              通过
            </el-button>
            <el-button v-if="isAdmin && scope.row.auditStatus === 0" type="danger" link @click="handleAudit(scope.row, 2)">
              拒绝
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
      width="750px"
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
          <el-input v-model="form.content" type="textarea" :rows="3" placeholder="请输入题目内容" @blur="checkDuplicate"></el-input>
        </el-form-item>
        <el-alert v-if="duplicateResult.hasDuplicate" title="检测到相似题目" type="warning" :closable="false" style="margin-bottom: 15px;">
          <template #default>
            <div v-for="(dup, idx) in duplicateResult.duplicates" :key="idx" class="duplicate-item">
              相似度: {{ (dup.similarity * 100).toFixed(0) }}% - {{ dup.content.substring(0, 50) }}...
            </div>
          </template>
        </el-alert>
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
            <span v-if="form.questionType === 2">多选：如 ABC（顺序无关）</span>
            <span v-if="form.questionType === 3">判断：对 或 错</span>
            <span v-if="form.questionType === 4">填空：答案内容（多个答案用|分隔）</span>
          </div>
        </el-form-item>
        <el-form-item label="解析">
          <el-input v-model="form.analysis" type="textarea" :rows="2" placeholder="请输入解析说明，学生交卷后可见"></el-input>
        </el-form-item>
        <el-form-item label="难度" prop="difficulty">
          <el-rate v-model="form.difficulty" show-score text-color="#ff9900" score-template="{value}"></el-rate>
        </el-form-item>
        <el-form-item label="知识点标签">
          <el-select v-model="form.tagIds" multiple placeholder="请选择知识点标签" style="width: 100%;">
            <el-option v-for="tag in allTags" :key="tag.id" :label="tag.tagName" :value="tag.id"></el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog title="修改历史" v-model="historyDialogVisible" width="700px">
      <el-timeline>
        <el-timeline-item
          v-for="(item, idx) in questionHistory"
          :key="item.id"
          :timestamp="item.createTime"
          placement="top"
        >
          <el-card>
            <template #header>
              <div class="history-header">
                <el-tag :type="getOperationTypeTag(item.operationType)">{{ item.operationType }}</el-tag>
                <span class="operator">操作人: {{ item.operatorName || '系统' }}</span>
              </div>
            </template>
            <div v-if="item.changeSummary" class="history-summary">
              <strong>变更摘要:</strong> {{ item.changeSummary }}
            </div>
            <el-collapse v-if="item.beforeContent || item.afterContent">
              <el-collapse-item title="查看详细变更">
                <div v-if="item.beforeContent" class="history-content">
                  <h4>修改前:</h4>
                  <pre>{{ formatJson(item.beforeContent) }}</pre>
                </div>
                <div v-if="item.afterContent" class="history-content">
                  <h4>修改后:</h4>
                  <pre>{{ formatJson(item.afterContent) }}</pre>
                </div>
              </el-collapse-item>
            </el-collapse>
          </el-card>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-if="questionHistory.length === 0" description="暂无修改历史"></el-empty>
    </el-dialog>

    <el-dialog title="标签管理" v-model="tagDialogVisible" width="600px">
      <div style="margin-bottom: 15px;">
        <el-button type="primary" size="small" @click="handleAddTag">
          <el-icon><Plus /></el-icon>
          新增标签
        </el-button>
      </div>
      <el-table :data="allTags" v-loading="tagLoading" stripe>
        <el-table-column prop="tagName" label="标签名称" width="150"></el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip></el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80"></el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160"></el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="scope">
            <el-button type="danger" link size="small" @click="handleDeleteTag(scope.row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog title="新增标签" v-model="addTagDialogVisible" width="400px">
      <el-form ref="tagFormRef" :model="tagForm" :rules="tagRules" label-width="80px">
        <el-form-item label="标签名称" prop="tagName">
          <el-input v-model="tagForm.tagName" placeholder="请输入标签名称"></el-input>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="tagForm.description" type="textarea" :rows="2" placeholder="请输入描述"></el-input>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="tagForm.sortOrder" :min="0"></el-input-number>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addTagDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitTag">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog title="审核备注" v-model="auditDialogVisible" width="400px">
      <el-form>
        <el-form-item label="审核状态">
          <el-tag :type="auditStatus === 1 ? 'success' : 'danger'">
            {{ auditStatus === 1 ? '通过' : '拒绝' }}
          </el-tag>
        </el-form-item>
        <el-form-item label="审核备注">
          <el-input v-model="auditRemark" type="textarea" :rows="3" placeholder="请输入审核备注（选填）"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAudit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Download,
  Upload,
  Plus,
  Search,
  Refresh,
  Edit,
  Delete,
  Clock,
  Collection
} from '@element-plus/icons-vue'
import {
  getQuestionPage,
  addQuestion,
  updateQuestion,
  deleteQuestion,
  importQuestion,
  exportTemplate,
  checkDuplicate,
  auditQuestion,
  batchAuditQuestions,
  getQuestionHistory,
  getAllTags,
  addTag,
  deleteTag,
  getQuestionById
} from '@/api/question'

const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const historyDialogVisible = ref(false)
const tagDialogVisible = ref(false)
const addTagDialogVisible = ref(false)
const auditDialogVisible = ref(false)
const formRef = ref(null)
const tagFormRef = ref(null)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])
const optionsText = ref('')
const allTags = ref([])
const questionHistory = ref([])
const tagLoading = ref(false)
const selectedIds = ref([])
const selectAll = ref(false)
const isIndeterminate = ref(false)
const currentQuestionId = ref(null)
const auditStatus = ref(0)
const auditRemark = ref('')

const duplicateResult = reactive({
  hasDuplicate: false,
  duplicates: []
})

const searchForm = reactive({
  questionType: null,
  knowledgePoint: '',
  difficulty: null,
  auditStatus: null,
  tagIds: []
})

const form = reactive({
  id: null,
  questionType: 1,
  content: '',
  options: '',
  answer: '',
  analysis: '',
  difficulty: 1,
  knowledgePoint: '',
  tagIds: []
})

const tagForm = reactive({
  tagName: '',
  description: '',
  sortOrder: 0
})

const rules = {
  questionType: [{ required: true, message: '请选择题型', trigger: 'change' }],
  content: [{ required: true, message: '请输入题目内容', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入答案', trigger: 'blur' }]
}

const tagRules = {
  tagName: [{ required: true, message: '请输入标签名称', trigger: 'blur' }]
}

const user = computed(() => {
  const userStr = localStorage.getItem('user')
  return userStr ? JSON.parse(userStr) : {}
})

const role = computed(() => {
  const roleStr = localStorage.getItem('role')
  return roleStr ? JSON.parse(roleStr) : {}
})

const isAdmin = computed(() => role.value?.roleCode === 'ADMIN')
const isAdminOrTeacher = computed(() => isAdmin.value || role.value?.roleCode === 'TEACHER')

const isEdit = computed(() => !!form.id)
const dialogTitle = computed(() => isEdit.value ? '编辑题目' : '新增题目')

const questionTypeMap = {
  1: { name: '单选题', tag: 'primary' },
  2: { name: '多选题', tag: 'success' },
  3: { name: '判断题', tag: 'warning' },
  4: { name: '填空题', tag: 'danger' }
}

const auditStatusMap = {
  0: { name: '待审核', tag: 'warning' },
  1: { name: '已通过', tag: 'success' },
  2: { name: '已拒绝', tag: 'danger' }
}

const operationTypeMap = {
  '新增': 'primary',
  '修改': 'warning',
  '删除': 'danger'
}

const getQuestionTypeName = (type) => questionTypeMap[type]?.name || '未知'
const getQuestionTypeTag = (type) => questionTypeMap[type]?.tag || 'info'
const getAuditStatusName = (status) => auditStatusMap[status]?.name || '未知'
const getAuditStatusTag = (status) => auditStatusMap[status]?.tag || 'info'
const getOperationTypeTag = (type) => operationTypeMap[type] || 'info'

const formatJson = (str) => {
  try {
    return JSON.stringify(JSON.parse(str), null, 2)
  } catch {
    return str
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      ...searchForm,
      tagIds: searchForm.tagIds.join(',')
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

const fetchTags = async () => {
  try {
    const res = await getAllTags()
    allTags.value = res.data || []
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  fetchData()
  fetchTags()
})

const handleSearch = () => {
  pageNum.value = 1
  fetchData()
}

const handleReset = () => {
  searchForm.questionType = null
  searchForm.knowledgePoint = ''
  searchForm.difficulty = null
  searchForm.auditStatus = null
  searchForm.tagIds = []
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
  form.tagIds = []
  optionsText.value = ''
  duplicateResult.hasDuplicate = false
  duplicateResult.duplicates = []
  dialogVisible.value = true
}

const handleEdit = async (row) => {
  try {
    const res = await getQuestionById(row.id)
    const q = res.data
    
    form.id = q.id
    form.questionType = q.questionType
    form.content = q.content
    form.options = q.options
    form.answer = q.answer
    form.analysis = q.analysis
    form.difficulty = q.difficulty
    form.knowledgePoint = q.knowledgePoint
    
    try {
      form.tagIds = JSON.parse(q.knowledgeTags || '[]')
    } catch {
      form.tagIds = []
    }
    
    if (q.options) {
      try {
        const opts = JSON.parse(q.options)
        optionsText.value = opts.join('\n')
      } catch {
        optionsText.value = q.options
      }
    } else {
      optionsText.value = ''
    }
    
    duplicateResult.hasDuplicate = false
    duplicateResult.duplicates = []
    dialogVisible.value = true
  } catch (error) {
    console.error(error)
  }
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

const checkDuplicate = async () => {
  if (!form.content.trim()) {
    return
  }
  try {
    const res = await checkDuplicate(form.content, form.id)
    duplicateResult.hasDuplicate = res.data.hasDuplicate
    duplicateResult.duplicates = res.data.duplicates || []
  } catch (error) {
    console.error(error)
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
      await addQuestion(form)
      ElMessage.success('添加成功，等待管理员审核')
    }
    dialogVisible.value = false
    fetchData()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

const handleViewHistory = async (row) => {
  try {
    const res = await getQuestionHistory(row.id)
    questionHistory.value = res.data || []
    historyDialogVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

const handleOpenTagManage = () => {
  tagDialogVisible.value = true
}

const handleAddTag = () => {
  tagForm.tagName = ''
  tagForm.description = ''
  tagForm.sortOrder = 0
  addTagDialogVisible.value = true
}

const handleSubmitTag = async () => {
  try {
    await tagFormRef.value.validate()
    await addTag(tagForm)
    ElMessage.success('添加成功')
    addTagDialogVisible.value = false
    fetchTags()
  } catch (error) {
    console.error(error)
  }
}

const handleDeleteTag = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该标签吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteTag(row.id)
    ElMessage.success('删除成功')
    fetchTags()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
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

const handleAudit = (row, status) => {
  currentQuestionId.value = row.id
  auditStatus.value = status
  auditRemark.value = ''
  auditDialogVisible.value = true
}

const confirmAudit = async () => {
  try {
    await auditQuestion({
      questionId: currentQuestionId.value,
      auditStatus: auditStatus.value,
      remark: auditRemark.value
    })
    ElMessage.success('审核成功')
    auditDialogVisible.value = false
    fetchData()
  } catch (error) {
    console.error(error)
  }
}

const handleSelectionChange = (val) => {
  selectedIds.value = val.map(item => item.id)
  isIndeterminate.value = val.length > 0 && val.length < tableData.value.length
  selectAll.value = val.length === tableData.value.length
}

const handleSelectAll = (val) => {
  if (val) {
    selectedIds.value = tableData.value.map(item => item.id)
  } else {
    selectedIds.value = []
  }
  isIndeterminate.value = false
}

const handleBatchAudit = async (status) => {
  try {
    await ElMessageBox.confirm(`确定要批量${status === 1 ? '通过' : '拒绝'}选中的${selectedIds.value.length}道题目吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await batchAuditQuestions({
      questionIds: selectedIds.value,
      auditStatus: status
    })
    ElMessage.success('批量审核成功')
    selectedIds.value = []
    selectAll.value = false
    fetchData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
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

.table-toolbar {
  margin-bottom: 15px;
  display: flex;
  gap: 10px;
  align-items: center;
}

.duplicate-item {
  font-size: 12px;
  margin-bottom: 5px;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.operator {
  color: #909399;
  font-size: 12px;
}

.history-summary {
  margin-bottom: 10px;
  color: #606266;
}

.history-content pre {
  white-space: pre-wrap;
  word-break: break-all;
  background: #f5f7fa;
  padding: 10px;
  border-radius: 4px;
  font-size: 12px;
  max-height: 300px;
  overflow-y: auto;
}
</style>
