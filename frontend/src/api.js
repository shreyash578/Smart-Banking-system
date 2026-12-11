const API_ROOT = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api').replace(/\/$/, '');

export async function api(path, options = {}) {
  const token = localStorage.getItem('northstar-token');
  const response = await fetch(`${API_ROOT}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });

  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    if (response.status === 401) localStorage.removeItem('northstar-token');
    throw new Error(problem.message ?? problem.error ?? 'Something went wrong. Please try again.');
  }

  return response.status === 204 ? null : response.json();
}

export const money = (value) => new Intl.NumberFormat('en-US', {
  style: 'currency', currency: 'USD', maximumFractionDigits: 2,
}).format(Number(value ?? 0));
