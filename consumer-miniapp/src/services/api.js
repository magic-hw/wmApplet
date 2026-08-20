const API_BASE = 'http://localhost:8080/api/v1';
export function request(path, options = {}) { return new Promise((resolve, reject) => wx.request({ url: API_BASE + path, ...options, success: res => res.statusCode >= 200 && res.statusCode < 300 ? resolve(res.data) : reject(res), fail: reject })); }
module.exports = { merchants: () => request('/catalog/merchants'), products: id => request(`/catalog/merchants/${id}/products`), createOrder: data => request('/orders', { method: 'POST', data }), pay: id => request(`/orders/${id}/pay`, { method: 'POST' }) };
