const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:8080/api/v1';
export async function request(path, init = {}) {
  const response = await fetch(`${API_BASE}${path}`, { ...init, headers: { 'Content-Type': 'application/json', ...(init.headers || {}) } });
  if (!response.ok) throw new Error(`${response.status} ${await response.text()}`);
  return response.json();
}
export const getDashboard = () => request('/operations/dashboard');
export const getOrders = () => Promise.resolve([]);
