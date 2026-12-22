async function request(path, options) {
  const response = await fetch(`/api/monitors${path}`, options)
  if (!response.ok) throw new Error(response.status === 400 ? 'Please check the form values.' : `Server error (${response.status})`)
  return response.status === 204 ? null : response.json()
}

export const listMonitors = () => request('')
export const listChecks = (id) => request(`/${id}/checks`)
export const deleteMonitor = (id) => request(`/${id}`, { method: 'DELETE' })
export const createMonitor = (monitor) =>
  request('', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(monitor) })
