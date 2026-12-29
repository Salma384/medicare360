export type Snapshot = {
  occupancy?: { rate: number; booked: number; total: number }
  diagnostics?: { label: string; count: number }[]
  consultations?: Record<string, number>
}
export function series(data: Snapshot, booked: string, free: string) {
  const slots = data.occupancy
  return [
    slots && slots.total > 0
      ? [
          { label: booked, count: slots.booked },
          { label: free, count: slots.total - slots.booked },
        ]
      : [],
    data.diagnostics ?? [],
    Object.entries(data.consultations ?? {}).map(([label, count]) => ({ label, count })),
  ]
}
export function reportParams(search: string) {
  const input = new URLSearchParams(search)
  const allowed = ['clinic', 'service', 'doctor', 'start', 'end']
  const output = new URLSearchParams()
  for (const key of allowed) {
    const value = input.get(key)
    if (value) output.set(key, value)
  }
  return output.toString()
}

export function validPeriod(from: string, to: string) {
  if (!from && !to) return true
  const days = (Date.parse(to) - Date.parse(from)) / 86400000
  return days >= 0 && days <= 365
}
