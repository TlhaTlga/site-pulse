import { useCallback, useEffect, useState } from 'react'
import { createMonitor, deleteMonitor, listMonitors } from './api.js'
import AddMonitor from './AddMonitor.jsx'
import MonitorCard from './MonitorCard.jsx'

const REFRESH_MS = 5000

export default function App() {
  const [monitors, setMonitors] = useState(null)
  const [error, setError] = useState('')

  const refresh = useCallback(async () => {
    try {
      setMonitors(await listMonitors())
      setError('')
    } catch {
      setError('Cannot reach the server. Trying again...')
    }
  }, [])

  useEffect(() => {
    refresh()
    const timer = setInterval(refresh, REFRESH_MS)
    return () => clearInterval(timer)
  }, [refresh])

  async function add(monitor) {
    await createMonitor(monitor)
    await refresh()
  }

  async function remove(id) {
    try {
      await deleteMonitor(id)
    } catch (e) {
      setError(e.message)
    }
    await refresh()
  }

  const down = monitors?.filter((m) => m.lastCheck && !m.lastCheck.up).length ?? 0

  return (
    <main>
      <header>
        <div>
          <h1>site-pulse</h1>
          <p className="muted">Uptime and response time, refreshed every {REFRESH_MS / 1000} seconds</p>
        </div>
        {monitors?.length > 0 && (
          <span className={`summary ${down ? 'bad' : 'good'}`}>{down ? `${down} site(s) down` : 'All sites are up'}</span>
        )}
      </header>
      <AddMonitor onAdd={add} />
      {error && <p className="error" role="alert">{error}</p>}
      {monitors?.length === 0 && <p className="muted">No sites yet. Add your first one above.</p>}
      <section className="grid">
        {monitors?.map((m) => <MonitorCard key={m.id} monitor={m} onDelete={() => remove(m.id)} />)}
      </section>
    </main>
  )
}
