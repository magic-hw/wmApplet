const API_BASE = 'http://localhost:8080/api/v1';
export function request(path, options = {}) { return new Promise((resolve, reject) => wx.request({ url: API_BASE + path, ...options, success: res => res.statusCode >= 200 && res.statusCode < 300 ? resolve(res.data) : reject(res), fail: reject })); }
module.exports = { claim: id => request(`/rider/orders/${id}/claim`, { method: 'POST' }), complete: id => request(`/rider/orders/${id}/complete`, { method: 'POST' }) };
