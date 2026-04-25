import request from '@/utils/request'

export function startExam(paperId) {
  return request.post(`/exam/start/${paperId}`)
}

export function saveAnswer(data) {
  return request.post('/exam/save-answer', null, { params: data })
}

export function submitExam(recordId) {
  return request.post(`/exam/submit/${recordId}`)
}

export function getRecordDetail(recordId) {
  return request.get(`/exam/record/${recordId}`)
}

export function getRecordAnswers(recordId) {
  return request.get(`/exam/answers/${recordId}`)
}

export function reportScreenSwitch(recordId) {
  return request.post(`/exam/screen-switch/${recordId}`)
}

export function getMyRecords() {
  return request.get('/exam/my-records')
}
