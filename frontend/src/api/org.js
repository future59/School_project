import request from './request'

// Majors
export const getMajors = () => request.get('/majors')
export const createMajor = (data) => request.post('/majors', data)
export const updateMajor = (id, data) => request.put(`/majors/${id}`, data)
export const deleteMajor = (id) => request.delete(`/majors/${id}`)

// Classes
export const getClasses = () => request.get('/classes')
export const createClass = (data) => request.post('/classes', data)
export const updateClass = (id, data) => request.put(`/classes/${id}`, data)
export const deleteClass = (id) => request.delete(`/classes/${id}`)

// Users
export const getUsers = (params) => request.get('/users', { params })
export const createUser = (data) => request.post('/users', data)
export const updateUser = (id, data) => request.put(`/users/${id}`, data)
export const resetUserPassword = (id, data) => request.post(`/users/${id}/reset-password`, data)
