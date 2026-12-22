import { useEffect, useState } from 'react'
import { Area, AreaChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { listChecks } from './api.js'
import { formatUptime, statusOf } from './format.js'

export default function MonitorCard({ monitor, onDelete }) {
  const [checks, setChecks] = useState([])
  const lastCheckedAt = monitor.lastCheck?.checkedAt

  // Load the history again only when there is a new check.
  useEffect(() => {
    let current = true
    listChecks(monitor.id).then((data) => current && setChecks(data)).catch(() => {})
    return () => { current = false }
  }, [monitor.id, lastCheckedAt])

  const status = statusOf(monitor.lastCheck)
  const time = (value) => new Date(value).toLocaleTimeString([], { hour12: false })
  // A failed check has no meaningful response time: null leaves a gap in the chart.
  const points = checks.map((c) => ({ time: c.checkedAt, ms: c.up ? c.responseMs : null }))

  return (
    <article className="card">
      <div className="row">
        <h2>{monitor.name}</h2>
        <span className={`badge ${status.kind}`}>{status.text}</span>
      </div>
      <a href={monitor.url} target="_blank" rel="noreferrer">{monitor.url}</a>

      <dl>
        <div><dt>Uptime (24 h)</dt><dd>{formatUptime(monitor.uptime24h)}</dd></div>
        <div><dt>Average</dt><dd>{monitor.averageMs24h == null ? '-' : `${monitor.averageMs24h} ms`}</dd></div>
        <div><dt>Last</dt><dd>{monitor.lastCheck?.up ? `${monitor.lastCheck.responseMs} ms` : '-'}</dd></div>
      </dl>

      <ResponsiveContainer width="100%" height={110}>
        <AreaChart data={points} margin={{ top: 6, right: 0, bottom: 0, left: 0 }}>
          <XAxis dataKey="time" hide />
          <YAxis width={56} tickLine={false} axisLine={false} tick={{ fontSize: 11, fill: '#6b7689' }} unit="ms" tickCount={3} />
          <Tooltip labelFormatter={time} formatter={(ms) => [`${ms} ms`, 'Response']} />
          <Area dataKey="ms" stroke="#2f6fed" strokeWidth={2} fill="#2f6fed" fillOpacity={0.12} isAnimationActive={false} />
        </AreaChart>
      </ResponsiveContainer>

      <div className="bars" aria-hidden="true">
        {checks.map((c) => <i key={c.checkedAt} className={c.up ? 'up' : 'down'} title={`${time(c.checkedAt)} ${c.error ?? 'OK'}`} />)}
      </div>
      <button className="link" onClick={onDelete}>Remove</button>
    </article>
  )
}
