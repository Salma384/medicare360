import {expect,it} from 'vitest'
import {series,dataUrl} from './model'
it('keeps filters and strips download and refresh flags',()=>{
  expect(dataUrl('https://localhost/medicare/dashboard?clinic=1&refresh=true&export=pdf'))
    .toBe('https://localhost/medicare/dashboard/data?clinic=1')
})
it('never synthesizes unavailable indicators',()=>{
  expect(series({},'a','b')).toEqual([[],[],[]])
})
it('shows slot distribution and diagnoses',()=>{
  const data={occupancy:{rate:25,booked:1,total:4},diagnostics:[{label:'A',count:2}]}
  expect(series(data,'a','b')[0][1].count).toBe(3)
  expect(series(data,'a','b')[1]).toEqual(data.diagnostics)
})
