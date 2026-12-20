const envBase = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '');
export const API_BASE = envBase ? `${envBase}/api` : '/api';

async function request(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
    ...options,
  });

  if (res.status === 204) return null;

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const details = data.details ? ' — ' + Object.values(data.details).join(', ') : '';
    throw new Error((data.error || `HTTP ${res.status}`) + details);
  }
  return data;
}

export const api = {
  health: () => request('/health'),
  metrics: () => request('/metrics'),
  listIncidents: ({ search = '', severity = 'ALL', status = 'ALL' } = {}) => {
    const params = new URLSearchParams();
    if (search.trim()) params.set('search', search.trim());
    if (severity !== 'ALL') params.set('severity', severity);
    if (status !== 'ALL') params.set('status', status);
    const qs = params.toString();
    return request(`/incidents${qs ? `?${qs}` : ''}`);
  },
  createIncident: (payload) =>
    request('/incidents', { method: 'POST', body: JSON.stringify(payload) }),
  updateStatus: (id, status) =>
    request(`/incidents/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
  generatePostmortem: (id) =>
    request(`/incidents/${id}/postmortem`, { method: 'POST' }),
  deleteIncident: (id) => request(`/incidents/${id}`, { method: 'DELETE' }),
};
