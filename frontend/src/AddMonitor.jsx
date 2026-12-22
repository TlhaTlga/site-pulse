import { useState } from 'react'

const EMPTY = { name: '', url: '', intervalSeconds: 60 }

export default function AddMonitor({ onAdd }) {
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState('')
  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  async function submit(event) {
    event.preventDefault()
    try {
      await onAdd({ ...form, intervalSeconds: Number(form.intervalSeconds) })
      setForm(EMPTY)
      setError('')
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <form onSubmit={submit} className="add">
      <input name="name" aria-label="Name" placeholder="Name" value={form.name} onChange={change} maxLength={80} required />
      <input name="url" aria-label="Address" type="url" placeholder="https://example.com" value={form.url} onChange={change} required />
      <select name="intervalSeconds" aria-label="Check interval" value={form.intervalSeconds} onChange={change}>
        <option value={10}>every 10 s</option>
        <option value={60}>every minute</option>
        <option value={300}>every 5 min</option>
      </select>
      <button>Add site</button>
      {error && <p className="error" role="alert">{error}</p>}
    </form>
  )
}
