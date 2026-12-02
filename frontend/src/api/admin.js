import request from './request'

export const adminLogin = (data) => request.post('/admin/employee/login', data)

export const getBoard = (params) => request.get('/admin/orders', { params })
export const getAdminOrder = (id) => request.get(`/admin/orders/${id}`)
export const acceptOrder = (id) => request.post(`/admin/orders/${id}/accept`)
export const rejectOrder = (id, reason) => request.post(`/admin/orders/${id}/reject`, { reason })
export const deliverOrder = (id) => request.post(`/admin/orders/${id}/deliver`)
export const completeOrder = (id) => request.post(`/admin/orders/${id}/complete`)

export const getDashboard = () => request.post('/admin/stats/dashboard')
export const refreshSales = () => request.post('/admin/sales/refresh')
