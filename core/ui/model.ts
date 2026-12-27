export type Snapshot = {
  occupancy?: {rate:number,booked:number,total:number}
  diagnostics?: {label:string,count:number}[]
  consultations?: Record<string,number>
}
export function series(data:Snapshot, booked:string, free:string) {
  const slots=data.occupancy
  return [
    slots && slots.total>0 ? [{label:booked,count:slots.booked},{label:free,count:slots.total-slots.booked}] : [],
    data.diagnostics ?? [],
    Object.entries(data.consultations ?? {}).map(([label,count])=>({label,count}))
  ]
}
export function dataUrl(href:string) {
  const url=new URL(href)
  url.pathname+='/data'
  url.searchParams.delete('refresh')
  url.searchParams.delete('export')
  return url.href
}
