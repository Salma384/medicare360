import { useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, PieChart, Pie, Cell } from 'recharts'
import {
  CalendarDays,
  Download,
  Activity,
  Users,
  Coins,
  TriangleAlert,
  FileText,
  RefreshCw,
  Check,
  ChartColumn,
} from 'lucide-react'
import {
  Button,
  Card,
  MetricCard,
  DataTable,
  EmptyState,
  Loader,
  ErrorState,
  StatusBadge,
  tr,
  en,
} from './components'
import { dashboard, role, canRead } from './shell'
import { series, type Snapshot, reportParams, validPeriod } from './model'

export type Report = Snapshot & {
  generatedAt: string
  revenue?: { amount: number; currency: string }
  stock?: number
}
export function useReport(params = '', revision = 0) {
  return useQuery<Report>({
    queryKey: ['report', params, revision],
    enabled: canRead,
    retry: false,
    gcTime: 0,
    refetchOnWindowFocus: false,
    queryFn: async ({ signal }) => {
      const url = new URL(dashboard + '/data', location.origin)
      url.search = params
      if (revision) url.searchParams.set('refresh', 'true')
      const reply = await fetch(url, { signal, redirect: 'error' })
      if (!reply.ok) throw Error()
      return reply.json()
    },
  })
}
export function money(report?: Report) {
  return (
    report?.revenue &&
    new Intl.NumberFormat(en ? 'en' : 'fr', {
      style: 'currency',
      currency: report.revenue.currency,
    }).format(report.revenue.amount)
  )
}
export function Exports({ params = '' }: { params?: string }) {
  const [open, setOpen] = useState(false)
  return (
    <div
      className="exports"
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setOpen(false)
      }}
      onKeyDown={(e) => {
        if (e.key === 'Escape') setOpen(false)
      }}
    >
      <Button className="primary" aria-expanded={open} onClick={() => setOpen(!open)}>
        <Download />
        {tr('Exporter', 'Export')}
      </Button>
      {open && (
        <div className="suggest">
          {['pdf', 'xlsx'].map((format) => (
            <a
              key={format}
              href={
                dashboard +
                '?' +
                new URLSearchParams({
                  ...Object.fromEntries(new URLSearchParams(params)),
                  export: format,
                })
              }
              onClick={() => setOpen(false)}
            >
              {format === 'xlsx' ? 'Excel' : 'PDF'}
            </a>
          ))}
        </div>
      )}
    </div>
  )
}
function FilterBar({ apply }: { apply: (params: string) => void }) {
  const query = new URLSearchParams(location.search)
  const [error, setError] = useState(false)
  const initial = (key: string) =>
    query.get(key) ?? document.querySelector<HTMLInputElement>('#filters input[name=' + key + ']')?.value
  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    const from = String(form.get('start')),
      to = String(form.get('end'))
    if (!validPeriod(from, to)) {
      setError(true)
      return
    }
    setError(false)
    const params = new URLSearchParams()
    form.forEach((v, k) => {
      if (v) params.set(k, String(v))
    })
    apply(params.toString())
  }
  return (
    <form className="panel filter" onSubmit={submit}>
      <fieldset>
        <legend>{tr('Période', 'Period')}</legend>
        <div className="dates">
          <input
            aria-label={tr('Du', 'From')}
            type="date"
            name="start"
            defaultValue={initial('start')}
          />
          <input aria-label={tr('Au', 'Until')} type="date" name="end" defaultValue={initial('end')} />
        </div>
      </fieldset>
      {['clinic', 'service', 'doctor'].map((key, i) => (
        <label key={key}>
          {[tr('Clinique', 'Clinic'), tr('Service', 'Department'), tr('Médecin', 'Physician')][i]}
          <input
            type={i === 1 ? 'text' : 'number'}
            name={key}
            defaultValue={initial(key)}
            min="1"
            maxLength={60}
            placeholder={
              i === 1 ? tr('Tous les services', 'All departments') : tr('Tous • ID', 'All • ID')
            }
          />
        </label>
      ))}
      <Button type="submit" className="primary">
        <Check />
        {tr('Appliquer', 'Apply')}
      </Button>
      {error && (
        <p role="alert">
          {tr(
            'Indiquez deux dates dans l’ordre, sur 366 jours maximum.',
            'Enter both dates in order, up to 366 days.',
          )}
        </p>
      )}
    </form>
  )
}
export function ChartCard({
  title,
  rows,
  donut = false,
}: {
  title: string
  rows?: { label: string; count: number }[]
  donut?: boolean
}) {
  const colors = ['#007b70', '#82d9b9', '#dce6e3']
  return (
    <Card title={title} icon={ChartColumn} style="chart">
      {!rows?.some((row) => row.count > 0) ? (
        <EmptyState empty={!!rows} />
      ) : (
        <div className={donut ? 'ring' : ''}>
          <ResponsiveContainer width="100%" height={210}>
            {donut ? (
              <PieChart>
                <Pie data={rows} dataKey="count" nameKey="label" innerRadius="62%" outerRadius="89%">
                  {rows.map((r, i) => (
                    <Cell key={r.label} fill={colors[i % 3]} />
                  ))}
                </Pie>
                <Tooltip />
              </PieChart>
            ) : (
              <BarChart data={rows} layout="vertical" margin={{ right: 30 }}>
                <XAxis type="number" hide />
                <YAxis type="category" dataKey="label" width={110} tick={{ fontSize: 12 }} />
                <Bar
                  dataKey="count"
                  name={title}
                  fill="#007b70"
                  radius={[0, 6, 6, 0]}
                  label={{ position: 'right' }}
                />
                <Tooltip />
              </BarChart>
            )}
          </ResponsiveContainer>
          {donut && (
            <div>
              {rows.map((r) => (
                <p key={r.label}>
                  {r.label} <b>{r.count}</b>
                </p>
              ))}
            </div>
          )}
        </div>
      )}
    </Card>
  )
}
export function Dashboard() {
  const [params, setParams] = useState(() => reportParams(location.search))
  const [rev, bump] = useState(0)
  const { data, isPending, isFetching, isError } = useReport(params, rev)
  const [slots, diags, consults] = series(data ?? {}, tr('Réservés', 'Booked'), tr('Libres', 'Free'))
  const medical = ['MEDECIN', 'ADMIN'].includes(role)
  const pharmacy = ['PHARMACIEN', 'ADMIN'].includes(role)
  const finance = ['COMPTABLE', 'ADMIN'].includes(role)
  const apply = (s: string) => {
    setParams(s)
    bump((r) => r + 1)
    history.replaceState(
      null,
      '',
      location.pathname + '?lang=' + document.documentElement.lang + '&' + s,
    )
  }
  return (
    <>
      <div className="heading">
        <h1>{tr('Pilotage hospitalier', 'Hospital dashboard')}</h1>
        <Button
          title={tr('Actualiser', 'Refresh')}
          aria-label={tr('Actualiser', 'Refresh')}
          disabled={isFetching}
          onClick={() => apply(params)}
        >
          <RefreshCw />
        </Button>
        <Exports params={params} />
      </div>
      <FilterBar apply={apply} />
      {isError ? (
        <ErrorState />
      ) : isPending ? (
        <Loader />
      ) : (
        <>
          <div className="metrics kpis">
            {medical && (
              <>
                <MetricCard
                  icon={CalendarDays}
                  title={tr('Occupation', 'Occupancy')}
                  value={data.occupancy && data.occupancy.rate + ' %'}
                  hint={
                    data.occupancy &&
                    data.occupancy.booked + ' / ' + data.occupancy.total + ' ' + tr('créneaux', 'slots')
                  }
                />
                <MetricCard
                  icon={Users}
                  title="Consultations"
                  value={data.consultations && consults.reduce((s, n) => s + n.count, 0)}
                />
              </>
            )}
            {finance && (
              <MetricCard icon={Coins} title={tr('Chiffre d’affaires', 'Revenue')} value={money(data)} />
            )}
            {pharmacy && (
              <MetricCard
                icon={TriangleAlert}
                title={tr('Ruptures de stock', 'Stock-outs')}
                value={data.stock}
              />
            )}
          </div>
          {medical && (
            <div className="split">
              <ChartCard
                title={tr('Activité des consultations par statut', 'Consultations by status')}
                rows={data.consultations && consults}
              />
              <ChartCard
                title={tr('Occupation des agendas', 'Schedule occupancy')}
                donut
                rows={data.occupancy && slots}
              />
            </div>
          )}
          <div className="pair">
            {medical && (
              <Card
                title={tr('Diagnostics fréquents (CIM-10)', 'Frequent diagnoses (ICD-10)')}
                icon={Activity}
              >
                {diags.length ? (
                  diags.map((r) => (
                    <div key={r.label} className="diag">
                      <span>{r.label}</span>
                      <meter value={r.count} max={diags[0].count} />
                      <b>{r.count}</b>
                    </div>
                  ))
                ) : (
                  <EmptyState empty={!!data.diagnostics} />
                )}
              </Card>
            )}
            {pharmacy && (
              <Card title={tr('Alertes de stock', 'Stock alerts')} icon={TriangleAlert}>
                {data.stock ? (
                  <a className="btn" href={dashboard + '?' + params + '#stock-details'}>
                    {tr('Voir les produits', 'View products')}
                  </a>
                ) : (
                  <DataTable
                    columns={tr(
                      'Produit|Stock actuel|Seuil|Statut',
                      'Product|Stock|Threshold|Status',
                    ).split('|')}
                    rows={data.stock === 0 ? [] : undefined}
                  />
                )}
              </Card>
            )}
            {finance && !medical && (
              <Card icon={FileText} title={tr('Rapports financiers', 'Financial reports')}>
                <Exports params={params} />
              </Card>
            )}
          </div>
          <div className="sync" role="status">
            {rev > 0 && <StatusBadge>{tr('Actualisé', 'Updated')}</StatusBadge>}{' '}
            {tr('Données du', 'Data as of')}{' '}
            {new Date(data.generatedAt).toLocaleString(en ? 'en' : 'fr')}
          </div>
        </>
      )}
    </>
  )
}
