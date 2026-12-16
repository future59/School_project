import request from './request'

export const getMyApplications = () => request.get('/applications/mine')
export const getApplication = (id) => request.get(`/applications/${id}`)
export const createApplication = (data) => request.post('/applications', data)
export const updateApplication = (id, data) => request.put(`/applications/${id}`, data)

export const uploadAttachment = (applicationId, file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post(`/applications/${applicationId}/attachments`, form)
}

export const deleteAttachment = (id) => request.delete(`/attachments/${id}`)

// The token rides in the axios interceptor; the browser saves the blob
// under the ORIGINAL file name (the server's stored name is internal).
export async function downloadAttachment(attachment) {
  const blob = await request.get(`/attachments/${attachment.id}`, { responseType: 'blob' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = attachment.originalName
  a.click()
  URL.revokeObjectURL(url)
}
