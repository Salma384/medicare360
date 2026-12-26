import {useEffect,useState} from 'react'
import {createRoot} from 'react-dom/client'
import {QueryClient,QueryClientProvider,useQuery} from '@tanstack/react-query'
import {Moon,Sun,ChartColumn,RefreshCw,CheckCircle2} from 'lucide-react'
import {BarChart,Bar,XAxis,YAxis,Tooltip,ResponsiveContainer} from 'recharts'
import i18next from 'i18next'
import {dataUrl,series,type Snapshot} from './model'
import './workspace.css'

const fr={theme:'Changer de thème',booked:'Réservés',free:'Libres',slots:'Créneaux',diagnoses:'Diagnostics',visits:'Consultations',empty:'Aucune série disponible pour cette sélection.',error:'Graphiques indisponibles',done:'Indicateurs actualisés',retry:'Réessayer'}
const en={theme:'Switch theme',booked:'Booked',free:'Free',slots:'Time slots',diagnoses:'Diagnoses',visits:'Consultations',empty:'No series available for this selection.',error:'Charts unavailable',done:'Indicators updated',retry:'Retry'}
void i18next.init({lng:document.documentElement.lang,fallbackLng:'fr',resources:{fr:{translation:fr},en:{translation:en}},initImmediate:false})
const t=(key:keyof typeof fr)=>i18next.t(key)

function Preferences(){
  const [dark,setDark]=useState(localStorage.getItem('m360-theme')==='dark')
  useEffect(()=>{
    document.documentElement.classList.toggle('night',dark)
    localStorage.setItem('m360-theme',dark?'dark':'light')
  },[dark])
  return <button className="theme-control" aria-label={t('theme')} aria-pressed={dark} onClick={()=>setDark(!dark)}>
    {dark?<Sun size={18}/>:<Moon size={18}/>}
  </button>
}

function Charts(){
  const [url,setUrl]=useState(dataUrl(location.href))
  const [selection,select]=useState(0)
  const [revision,update]=useState(0)
  const query=useQuery<Snapshot>({queryKey:[url,revision],retry:false,refetchOnWindowFocus:false,gcTime:0,
    queryFn:async({signal})=>{
      const response=await fetch(url,{signal,redirect:'error'})
      if(!response.ok) throw Error()
      return response.json()
    }})
  useEffect(()=>{
    function refresh(){setUrl(dataUrl(location.href));update(n=>n+1);select(0)}
    window.addEventListener('dashboard:update',refresh)
    return ()=>window.removeEventListener('dashboard:update',refresh)
  },[])
  const options=series(query.data??{},t('booked'),t('free'))
    .map((rows,i)=>({rows,title:[t('slots'),t('diagnoses'),t('visits')][i]}))
    .filter(group=>group.rows.length)
  const current=options[selection]??options[0]
  return <section className="analytics" aria-busy={query.isFetching}>
    {query.isPending?<div className="skeleton" role="progressbar" aria-label={t('slots')}/>:
      query.isError?<p role="alert">{t('error')} <button onClick={()=>query.refetch()}><RefreshCw size={15}/>{t('retry')}</button></p>:
      <>
        {revision>0&&<p role="status" className="flex items-center gap-2"><CheckCircle2 size={16}/>{t('done')}</p>}
        {!current?<p>{t('empty')}</p>:<>
          <header className="flex flex-wrap items-center gap-3"><ChartColumn size={22}/>
            {options.map((item,i)=><button key={item.title} aria-pressed={item===current} onClick={()=>select(i)}>{item.title}</button>)}
          </header>
          <ResponsiveContainer width="100%" height={Math.max(165,current.rows.length*46)}>
            <BarChart data={current.rows} layout="vertical" margin={{left:8,right:44,top:12}}>
              <XAxis type="number" allowDecimals={false} hide/>
              <YAxis dataKey="label" type="category" width={110} tickLine={false} axisLine={false} tick={{fill:'var(--color-text)',fontSize:12}}/>
              <Tooltip cursor={false} contentStyle={{background:'var(--bg-surface)',borderRadius:10}}/>
              <Bar dataKey="count" name={current.title} fill="#0caca3" radius={[0,8,8,0]} barSize={22} label={{position:'right',fill:'var(--color-text)'}}/>
            </BarChart>
          </ResponsiveContainer>
        </>}
      </>}
  </section>
}

const preferences=document.getElementById('preferences')
if(preferences) createRoot(preferences).render(<Preferences/>)
const charts=document.getElementById('charts')
if(charts) createRoot(charts).render(<QueryClientProvider client={new QueryClient()}><Charts/></QueryClientProvider>)
