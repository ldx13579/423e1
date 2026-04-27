import request from '@/utils/request'

export function getQuestionPage(params) {
  return request.get('/question/page', { params })
}

export function addQuestion(data) {
  return request.post('/question/add', data)
}

export function updateQuestion(data) {
  return request.put('/question/update', data)
}

export function deleteQuestion(id) {
  return request.delete(`/question/delete/${id}`)
}

export function getQuestionById(id) {
  return request.get(`/question/${id}`)
}

export function importQuestion(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/question/import', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

export function exportTemplate() {
  window.open('/api/question/export/template')
}

export function checkDuplicate(content, excludeQuestionId) {
  const params = { content }
  if (excludeQuestionId) {
    params.excludeQuestionId = excludeQuestionId
  }
  return request.get('/question/check-duplicate', { params })
}

export function auditQuestion(data) {
  return request.post('/question/audit', data)
}

export function batchAuditQuestions(data) {
  return request.post('/question/batch-audit', data)
}

export function getPendingAuditPage(params) {
  return request.get('/question/pending-audit', { params })
}

export function getQuestionHistory(questionId) {
  return request.get(`/question/history/${questionId}`)
}

export function getAllTags() {
  return request.get('/question/tags')
}

export function addTag(data) {
  return request.post('/question/tag', data)
}

export function updateTag(data) {
  return request.put('/question/tag', data)
}

export function deleteTag(id) {
  return request.delete(`/question/tag/${id}`)
}

export function getTagsByQuestionId(questionId) {
  return request.get(`/question/tags/question/${questionId}`)
}
