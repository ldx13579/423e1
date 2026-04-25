import request from '@/utils/request'

export function getPaperPage(params) {
  return request.get('/paper/page', { params })
}

export function generatePaper(data) {
  return request.post('/paper/generate', data)
}

export function getPaperDetail(id) {
  return request.get(`/paper/detail/${id}`)
}

export function getShuffledQuestions(id) {
  return request.get(`/paper/questions/shuffled/${id}`)
}
