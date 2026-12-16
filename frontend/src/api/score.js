import request from './request'

export const getMyScore = () => request.get('/scores/mine')
