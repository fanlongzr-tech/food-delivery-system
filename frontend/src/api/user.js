import request from './request'

export const login = (data) => request.post('/user/login', data)
export const getMe = () => request.get('/user/me')
export const getMenu = () => request.get('/user/menu')
export const getFlavors = (dishId) => request.get(`/user/dish/${dishId}/flavors`)
export const getSetmeal = (setmealId) => request.get(`/user/setmeal/${setmealId}`)

export const getAddresses = () => request.get('/user/address')
export const getDefaultAddress = () => request.get('/user/address/default')
export const createAddress = (data) => request.post('/user/address', data)
export const updateAddress = (id, data) => request.put(`/user/address/${id}`, data)
export const deleteAddress = (id) => request.delete(`/user/address/${id}`)
export const setDefaultAddress = (id) => request.put(`/user/address/${id}/default`)

export const getCart = () => request.get('/user/cart')
export const addCart = (data) => request.post('/user/cart', data)
export const updateCart = (id, number) => request.put(`/user/cart/${id}`, { number })
export const removeCart = (id) => request.delete(`/user/cart/${id}`)
export const clearCart = () => request.delete('/user/cart')

export const checkout = (data, idempotencyKey) => request.post('/user/checkout', data, {
  headers: { 'Idempotency-Key': idempotencyKey },
  skipErrorToast: true
})

export const getOrders = (params) => request.get('/user/orders', { params })
export const getOrder = (id) => request.get(`/user/orders/${id}`)
export const getUserStats = () => request.get('/user/orders/stats')
export const payOrder = (id) => request.post(`/user/orders/${id}/pay`)
export const cancelOrder = (id, reason) => request.post(`/user/orders/${id}/cancel`, { reason })
