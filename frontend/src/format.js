export function formatUptime(value) {
  if (value == null) return '-'
  // Round down: 99.99% must never be shown as a perfect 100%.
  return `${(Math.floor(value * 10) / 10).toFixed(1)}%`
}

export function statusOf(check) {
  if (!check) return { kind: 'wait', text: 'Waiting' }
  return check.up ? { kind: 'good', text: 'Up' } : { kind: 'bad', text: check.error ?? 'Down' }
}
