<template>
  <div class="generate-container">
    <el-card>
      <template #header>
        <span>自动组卷</span>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="试卷名称" prop="paperName">
          <el-input v-model="form.paperName" placeholder="请输入试卷名称" style="width: 400px;"></el-input>
        </el-form-item>
        
        <el-form-item label="总分" prop="totalScore">
          <el-input-number v-model="form.totalScore" :min="10" :max="1000" :step="10"></el-input-number>
          <span style="margin-left: 10px; color: #909399;">分</span>
        </el-form-item>
        
        <el-form-item label="考试时长" prop="duration">
          <el-input-number v-model="form.duration" :min="10" :max="300" :step="10"></el-input-number>
          <span style="margin-left: 10px; color: #909399;">分钟</span>
        </el-form-item>

        <el-form-item label="题目规则">
          <div class="rules-container">
            <div v-for="(rule, index) in form.questionRules" :key="index" class="rule-item">
              <div class="rule-header">
                <span class="rule-title">规则 {{ index + 1 }}</span>
                <el-button type="danger" link @click="removeRule(index)" v-if="form.questionRules.length > 1">
                  删除
                </el-button>
              </div>
              <el-form :inline="true" :model="rule" label-width="80px">
                <el-form-item label="题型">
                  <el-select v-model="rule.questionType" placeholder="请选择" style="width: 150px;">
                    <el-option label="单选题" :value="1"></el-option>
                    <el-option label="多选题" :value="2"></el-option>
                    <el-option label="判断题" :value="3"></el-option>
                    <el-option label="填空题" :value="4"></el-option>
                  </el-select>
                </el-form-item>
                <el-form-item label="知识点">
                  <el-input v-model="rule.knowledgePoint" placeholder="选填" style="width: 150px;"></el-input>
                </el-form-item>
                <el-form-item label="难度">
                  <el-select v-model="rule.difficulty" placeholder="选填" clearable style="width: 120px;">
                    <el-option label="简单" :value="1"></el-option>
                    <el-option label="较易" :value="2"></el-option>
                    <el-option label="一般" :value="3"></el-option>
                    <el-option label="较难" :value="4"></el-option>
                    <el-option label="困难" :value="5"></el-option>
                  </el-select>
                </el-form-item>
                <el-form-item label="题数">
                  <el-input-number v-model="rule.count" :min="1" :max="100"></el-input-number>
                </el-form-item>
                <el-form-item label="每题分数">
                  <el-input-number v-model="rule.scorePerQuestion" :min="1" :max="100"></el-input-number>
                </el-form-item>
              </el-form>
            </div>
            
            <el-button type="primary" plain @click="addRule" style="width: 100%;">
              <el-icon><Plus /></el-icon>
              添加规则
            </el-button>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleGenerate" :loading="loading">
            生成试卷
          </el-button>
          <el-button @click="goBack">
            返回
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { generatePaper } from '@/api/paper'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  paperName: '',
  totalScore: 100,
  duration: 60,
  questionRules: [
    {
      questionType: 1,
      knowledgePoint: '',
      difficulty: null,
      count: 10,
      scorePerQuestion: 10
    }
  ]
})

const rules = {
  paperName: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  totalScore: [{ required: true, message: '请输入总分', trigger: 'blur' }],
  duration: [{ required: true, message: '请输入考试时长', trigger: 'blur' }]
}

const addRule = () => {
  form.questionRules.push({
    questionType: 1,
    knowledgePoint: '',
    difficulty: null,
    count: 5,
    scorePerQuestion: 10
  })
}

const removeRule = (index) => {
  form.questionRules.splice(index, 1)
}

const handleGenerate = async () => {
  try {
    await formRef.value.validate()
    loading.value = true
    const res = await generatePaper(form)
    ElMessage.success('试卷生成成功')
    router.push('/paper')
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.push('/paper')
}
</script>

<style scoped>
.generate-container {
  padding: 0;
}

.rules-container {
  width: 100%;
}

.rule-item {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  padding: 15px;
  margin-bottom: 15px;
}

.rule-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
}

.rule-title {
  font-weight: bold;
  color: #303133;
}
</style>
