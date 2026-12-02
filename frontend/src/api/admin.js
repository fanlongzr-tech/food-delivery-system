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

export const getCategories = (type) => request.get('/admin/categories', { params: { type } })
export const createCategory = (data) => request.post('/admin/categories', data)
export const updateCategory = (id, data) => request.put(`/admin/categories/${id}`, data)
export const deleteCategory = (id) => request.delete(`/admin/categories/${id}`)

export const getDishes = (params) => request.get('/admin/dishes', { params })
export const getDish = (id) => request.get(`/admin/dishes/${id}`)
export const createDish = (data) => request.post('/admin/dishes', data)
export const updateDish = (id, data) => request.put(`/admin/dishes/${id}`, data)
export const updateDishStatus = (id, status) =>
  request.put(`/admin/dishes/${id}/status`, null, { params: { status } })
export const deleteDish = (id) => request.delete(`/admin/dishes/${id}`)
export const getDishSetmeals = (id) => request.get(`/admin/dishes/${id}/setmeals`)

export const getSetmeals = (params) => request.get('/admin/setmeals', { params })
export const getSetmealAdmin = (id) => request.get(`/admin/setmeals/${id}`)
export const createSetmeal = (data) => request.post('/admin/setmeals', data)
export const updateSetmeal = (id, data) => request.put(`/admin/setmeals/${id}`, data)
export const updateSetmealStatus = (id, status) =>
  request.put(`/admin/setmeals/${id}/status`, null, { params: { status } })
export const deleteSetmeal = (id) => request.delete(`/admin/setmeals/${id}`)

export const getEmployees = (keyword) =>
  request.get('/admin/employees', { params: { keyword } })
export const createEmployee = (data) => request.post('/admin/employees', data)
export const updateEmployee = (id, data) => request.put(`/admin/employees/${id}`, data)
export const deleteEmployee = (id) => request.delete(`/admin/employees/${id}`)

export const getUsersByPhone = (phone) =>
  request.get('/admin/users', { params: { phone } })

export const getDishSales = (dishId) => request.get(`/admin/sales/dish/${dishId}`)
export const getDailySales = (params) => request.get('/admin/sales/daily', { params })
export const getExplain = (params) => request.get('/admin/sales/explain', { params })
