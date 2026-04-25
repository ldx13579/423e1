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
