import request from './request'

export const getFirstQueue = () => request.get('/reviews/first')
export const firstReview = (applicationId, data) => request.post(`/reviews/first/${applicationId}`, data)

export const getSecondQueue = () => request.get('/reviews/second')
export const secondReview = (applicationId, data) => request.post(`/reviews/second/${applicationId}`, data)
export const batchSecondReview = (data) => request.post('/reviews/second/batch', data)

export const getReviewHistory = (applicationId) => request.get(`/reviews/${applicationId}/history`)
