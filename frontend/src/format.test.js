import { expect, test } from 'vitest'
import { formatUptime, statusOf } from './format.js'

test('uptime is rounded down', () => {
  expect(formatUptime(99.99)).toBe('99.9%')
  expect(formatUptime(100)).toBe('100.0%')
  expect(formatUptime(null)).toBe('-')
})

test('status text comes from the last check', () => {
  expect(statusOf(null).kind).toBe('wait')
  expect(statusOf({ up: true }).text).toBe('Up')
  expect(statusOf({ up: false, error: 'HTTP 500' })).toEqual({ kind: 'bad', text: 'HTTP 500' })
})
