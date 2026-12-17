import request from './request'

// My own score
export const getMyScore = () => request.get('/scores/mine')

// Rankings
export const getClassRanking = (classId) => request.get(`/scores/class/${classId}`)
export const getMajorRanking = (majorId) => request.get(`/scores/major/${majorId}`)

// Base scores (advisor / admin)
export const getBaseScores = (classId) => request.get('/base-scores', { params: { classId } })
export const upsertBaseScore = (studentId, data) => request.put(`/base-scores/${studentId}`, data)
export const importBaseScores = (classId, file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post(`/base-scores/import?classId=${classId}`, form)
}

// Deductions (advisor / admin)
export const getDeductions = (classId) => request.get('/deductions', { params: { classId } })
export const createDeduction = (data) => request.post('/deductions', data)
export const deleteDeduction = (id) => request.delete(`/deductions/${id}`)
export const importDeductions = (classId, file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post(`/deductions/import?classId=${classId}`, form)
}

// The template downloads are authenticated API calls, so they must go
// through axios (a plain window.open would not carry the JWT header).
async function downloadFile(url, name) {
  const blob = await request.get(url, { responseType: 'blob' })
  const objectUrl = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = objectUrl
  a.download = name
  a.click()
  URL.revokeObjectURL(objectUrl)
}

export const downloadBaseScoreTemplate = () =>
  downloadFile('/base-scores/template', 'base-score-template.xlsx')
export const downloadDeductionTemplate = () =>
  downloadFile('/deductions/template', 'deduction-template.xlsx')

// Excel exports (Stage 9)
export const exportClassRanking = (classId) =>
  downloadFile(`/exports/class-ranking?classId=${classId}`, `class-ranking-${classId}.xlsx`)
export const exportStudentReport = (studentId) =>
  downloadFile(`/exports/student-report?studentId=${studentId}`, `student-report-${studentId}.xlsx`)

// Class roster for dropdowns (advisor / rep / admin)
export const getClassStudents = (classId) => request.get(`/classes/${classId}/students`)
