import request from './request'

// Evaluation terms (read-only dropdown source)
export const getTerms = () => request.get('/terms')

// Categories (cap/weight rules per term)
export const getCategories = (params) => request.get('/categories', { params })
export const createCategory = (data) => request.post('/categories', data)
export const updateCategory = (id, data) => request.put(`/categories/${id}`, data)
export const deleteCategory = (id) => request.delete(`/categories/${id}`)
