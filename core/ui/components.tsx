import { useEffect, useRef, useState, type ReactNode, type ButtonHTMLAttributes } from 'react'
import { Inbox, AlertCircle, X, ChevronRight, ServerOff, type LucideIcon } from 'lucide-react'
import i18next from 'i18next'

export const en = document.documentElement.lang === 'en'
void i18next.init({
  lng: en ? 'en' : 'fr',
  fallbackLng: 'fr',
  initImmediate: false,
  resources: {
    fr: {
      translation: {
        unavailable: 'Source indisponible',
        empty: 'Aucune donnée',
        close: 'Fermer',
        loading: 'Chargement',
      },
    },
    en: {
      translation: {
        unavailable: 'Source unavailable',
        empty: 'No data',
        close: 'Close',
        loading: 'Loading',
      },
    },
  },
})
export const tr = (fr: string, english: string) => (en ? english : fr)
export const base = document.getElementById('premium')!.dataset.context!
export function Button(props: ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button type="button" {...props} className={'btn ' + (props.className ?? '')} />
}
export function StatusBadge({ children }: { children: ReactNode }) {
  return <span className="tag">{children}</span>
}
export function Card({
  title,
  icon: Icon,
  children,
  id,
  action,
  style = '',
}: {
  title: string
  icon?: LucideIcon
  children: ReactNode
  id?: string
  action?: ReactNode
  style?: string
}) {
  return (
    <section id={id} className={'panel ' + style}>
      <header>
        <h2>
          {Icon && <Icon />}
          {title}
        </h2>
        {action}
      </header>
      {children}
    </section>
  )
}
export function EmptyState({ empty = false, text }: { empty?: boolean; text?: string }) {
  const Icon = empty ? Inbox : ServerOff
  return (
    <div className="blank">
      <Icon size={23} />
      <span>{text ?? i18next.t(empty ? 'empty' : 'unavailable')}</span>
    </div>
  )
}
export function Loader() {
  return (
    <div className="loading" role="status">
      {i18next.t('loading')}…
    </div>
  )
}
export function ErrorState() {
  return (
    <p role="alert">
      <AlertCircle />
      {tr('Impossible de charger les indicateurs.', 'Unable to load indicators.')}
    </p>
  )
}
export function MetricCard({
  title,
  icon: Icon,
  value,
  hint,
}: {
  title: string
  icon: LucideIcon
  value?: ReactNode
  hint?: string
}) {
  return (
    <section className="panel metric">
      <div className="tile">
        <Icon />
      </div>
      <div>
        <h3>{title}</h3>
        <strong>{value ?? '—'}</strong>
        {(hint || value == null) && <small>{hint ?? i18next.t('unavailable')}</small>}
      </div>
    </section>
  )
}
export function DataTable({ columns, rows }: { columns: string[]; rows?: ReactNode[][] }) {
  return (
    <>
      <div className="scroll">
        <table>
          <thead>
            <tr>
              {columns.map((c) => (
                <th key={c}>{c}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows?.map((row, i) => (
              <tr key={i}>
                {row.map((v, j) => (
                  <td key={j}>{v}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {!rows?.length && <EmptyState empty={!!rows} />}
    </>
  )
}
export function Modal({
  title,
  children,
  close,
}: {
  title: string
  children: ReactNode
  close: () => void
}) {
  const ref = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    ref.current?.showModal()
  }, [])
  return (
    <dialog ref={ref} aria-label={title} onCancel={close}>
      <header>
        <h2>{title}</h2>
        <Button aria-label={i18next.t('close')} onClick={close}>
          <X />
        </Button>
      </header>
      {children}
    </dialog>
  )
}
export function Lookup({ label, path, icon: Icon }: { label: string; path: string; icon: LucideIcon }) {
  const [open, setOpen] = useState(false)
  const prescription = path === 'ordonnances'
  return (
    <>
      <Button className="row" onClick={() => setOpen(true)}>
        <Icon />
        {label}
        <ChevronRight />
      </Button>
      {open && (
        <Modal title={label} close={() => setOpen(false)}>
          <form
            onSubmit={(e) => {
              e.preventDefault()
              const id = new FormData(e.currentTarget).get('id')
              if (/^[1-9][0-9]*$/.test(String(id))) location.assign(base + '/' + path + '/' + id)
            }}
          >
            <label>
              {prescription
                ? tr('Identifiant de l’ordonnance', 'Prescription ID')
                : tr('Identifiant patient', 'Patient ID')}
              <input name="id" inputMode="numeric" required pattern="[1-9][0-9]*" maxLength={19} />
            </label>
            <Button type="submit" className="primary">
              {tr('Ouvrir', 'Open')}
            </Button>
          </form>
        </Modal>
      )}
    </>
  )
}
