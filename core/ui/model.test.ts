import { expect, it } from 'vitest'
import { series, reportParams, validPeriod } from './model'
it('keeps filters and strips download and refresh flags', () => {
  expect(
    reportParams('?clinic=1&refresh=true&export=pdf&lang=fr&_csrf=private'),
  ).toBe('clinic=1')
})
it('preserves department labels, physician and dates', () => {
  expect(
    reportParams(
      '?service=Soins+intensifs&doctor=12&start=2026-01-01&end=2026-02-01',
    ),
  ).toBe('service=Soins+intensifs&doctor=12&start=2026-01-01&end=2026-02-01')
})
it('accepts a default or inclusive leap year', () => {
  expect(validPeriod('', '')).toBe(true)
  expect(validPeriod('2024-01-01', '2024-12-31')).toBe(true)
})
it('rejects missing, reversed and excessive ranges', () => {
  expect(validPeriod('2026-01-01', '')).toBe(false)
  expect(validPeriod('2026-01-02', '2026-01-01')).toBe(false)
  expect(validPeriod('2024-01-01', '2025-01-01')).toBe(false)
})
it('never synthesizes unavailable indicators', () => {
  expect(series({}, 'a', 'b')).toEqual([[], [], []])
})
it('shows slot distribution and diagnoses', () => {
  const data = {
    occupancy: { rate: 25, booked: 1, total: 4 },
    diagnostics: [{ label: 'A', count: 2 }],
  }
  expect(series(data, 'a', 'b')[0][1].count).toBe(3)
  expect(series(data, 'a', 'b')[1]).toEqual(data.diagnostics)
})
