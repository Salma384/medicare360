import { useEffect, useState, type ReactNode } from 'react'
import {
  Home,
  Settings,
  ChartNoAxesColumn,
  CalendarDays,
  Video,
  Users,
  Pill,
  FlaskConical,
  CreditCard,
  Menu,
  Search,
  Folder,
  Activity,
  Shield,
  Sun,
  Moon,
  ClipboardList,
  Box,
  HeartPulse,
  UserRound,
  ChevronDown,
  X,
  type LucideIcon,
} from 'lucide-react'
import { base, tr, en, Button } from './components'

export const host = document.getElementById('premium')!
export const { role = '', page = '', user = '' } = host.dataset
const home = base + '/home'
export const dashboard = base + '/dashboard'
export const waiting = base + '/teleconsultation/attente'
export const canRead = !!document.querySelector('a[href="' + dashboard + '"]')
const roles: Record<string, string> = {
  ADMIN: tr('Administration', 'Administration'),
  MEDECIN: tr('Médecin', 'Physician'),
  PATIENT: tr('Patient', 'Patient'),
  INFIRMIER: tr('Infirmier', 'Nurse'),
  PHARMACIEN: tr('Pharmacie', 'Pharmacy'),
  LABORANTIN: tr('Laboratoire', 'Laboratory'),
  COMPTABLE: tr('Comptabilité', 'Accounting'),
}
type Entry = [LucideIcon, string, string]
const section = (id: string) => home + '#' + id
const tele: Entry = [
  Video,
  tr('Téléconsultation', 'Remote consultation'),
  role === 'PATIENT' ? waiting : section('doctor-queue'),
]
const visits: Entry = [CalendarDays, tr('Rendez-vous', 'Appointments'), section('visits')]
const patients: Entry = [Users, tr('Patients', 'Patients'), section('patients')]
const spaces: Record<string, Entry[]> = {
  ADMIN: [
    [Users, tr('Utilisateurs', 'Users'), base + '/admin/utilisateurs'],
    [Shield, tr('Journal d’audit', 'Audit log'), base + '/admin/audit'],
    [Activity, tr('Supervision', 'Monitoring'), base + '/health'],
  ],
  MEDECIN: [
    [CalendarDays, tr('Mon agenda', 'Schedule'), section('visits')],
    patients,
    tele,
    [HeartPulse, tr('Consultations', 'Consultations'), section('activity')],
  ],
  PATIENT: [
    visits,
    tele,
    [Folder, tr('Mon dossier', 'Medical records'), section('documents')],
    [CreditCard, tr('Mes factures', 'Invoices'), section('bills')],
  ],
  INFIRMIER: [
    [CalendarDays, tr('Planning', 'Schedule'), section('schedule')],
    patients,
    [ClipboardList, tr('Soins', 'Care'), section('care')],
    [Activity, tr('Constantes', 'Vitals'), section('vitals')],
  ],
  PHARMACIEN: [
    [Box, tr('Catalogue', 'Catalog'), section('stock')],
    [Pill, tr('Stocks et lots', 'Inventory and lots'), section('stock')],
    [ClipboardList, tr('Délivrances', 'Dispensing'), section('dispensing')],
    [Activity, tr('Alertes', 'Alerts'), section('alerts')],
  ],
  LABORANTIN: [
    [FlaskConical, tr('Demandes d’analyses', 'Test requests'), section('requests')],
    [ClipboardList, tr('Prélèvements', 'Samples'), section('samples')],
    [ChartNoAxesColumn, tr('Résultats', 'Results'), section('results')],
  ],
  COMPTABLE: [
    [ClipboardList, tr('Factures', 'Invoices'), section('bills')],
    [CreditCard, tr('Paiements', 'Payments'), section('payments')],
    [Shield, tr('Mutuelles', 'Insurers'), section('insurance')],
  ],
}
const links: Entry[] = [[Home, tr('Accueil', 'Home'), home], ...(spaces[role] ?? [])]
if (canRead)
  links.splice(role === 'ADMIN' ? 1 : links.length, 0, [
    ChartNoAxesColumn,
    tr('Tableau de bord', 'Dashboard'),
    dashboard,
  ])
const profile: Entry = [UserRound, tr('Mon profil', 'My profile'), base + '/profil']
links.push(profile)
const initials = user.slice(0, 2).toUpperCase()
function Sidebar({ close }: { close: () => void }) {
  return (
    <aside id="navigation">
      <a href={home} className="wordmark">
        <i />
        MediCare360
      </a>
      <nav>
        {links.map(([Icon, name, path]) => (
          <a
            key={name}
            href={path}
            onClick={close}
            aria-current={
              path === location.pathname || (page === 'teleconsultation-chat' && Icon === Video)
                ? 'page'
                : undefined
            }
          >
            <Icon />
            {name}
          </a>
        ))}
      </nav>
      <a className="person" href={profile[2]}>
        <span className="avatar">{initials}</span>
        <span>
          {user}
          <small>{roles[role]}</small>
        </span>
        <ChevronDown />
      </a>
      <a href={profile[2]}>
        <Settings />
        {tr('Compte et déconnexion', 'Account and sign out')}
      </a>
    </aside>
  )
}
function Topbar({ toggle, open }: { toggle: () => void; open: boolean }) {
  const [query, setQuery] = useState('')
  const [dark, setDark] = useState(localStorage.getItem('m360-theme') === 'dark')
  useEffect(() => {
    document.documentElement.classList.toggle('night', dark)
    localStorage.setItem('m360-theme', dark ? 'dark' : 'light')
  }, [dark])
  const matches = links.filter(([, text]) => text.toLowerCase().includes(query.trim().toLowerCase()))
  const title = links.find(([, , path]) => path === location.pathname)?.[1] ?? tele[1]
  return (
    <header className="topbar">
      <Button
        className="mobile"
        aria-label="Menu"
        aria-expanded={open}
        aria-controls="navigation"
        onClick={toggle}
      >
        {open ? <X /> : <Menu />}
      </Button>
      <div className="crumb">
        <Home />
        {roles[role]}
        <span>/</span>
        <b>{title}</b>
      </div>
      <div
        className="finder"
        onKeyDown={(e) => {
          if (e.key === 'Escape') setQuery('')
        }}
        onBlur={(e) => {
          if (!e.currentTarget.contains(e.relatedTarget)) setQuery('')
        }}
      >
        <Search />
        <input
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          aria-label={tr('Rechercher un module', 'Search modules')}
          placeholder={tr('Rechercher dans mon espace…', 'Search my workspace…')}
        />
        {query && (
          <div className="suggest">
            {matches.map(([, label, url]) => (
              <a key={label} href={url} onClick={() => setQuery('')}>
                {label}
              </a>
            ))}
            {!matches.length && tr('Aucun résultat', 'No matches')}
          </div>
        )}
      </div>
      <Button
        className="theme-control"
        aria-label={tr('Changer de thème', 'Change theme')}
        aria-pressed={dark}
        onClick={() => setDark(!dark)}
      >
        {dark ? <Sun /> : <Moon />}
      </Button>
      <select
        aria-label="Langue / Language"
        value={en ? 'en' : 'fr'}
        onChange={(e) => {
          const url = new URL(location.href)
          url.searchParams.set('lang', e.target.value)
          url.searchParams.delete('refresh')
          location.assign(url)
        }}
      >
        <option value="fr">FR</option>
        <option value="en">EN</option>
      </select>
      <a href={profile[2]} className="avatar" aria-label={profile[1]}>
        {initials}
      </a>
    </header>
  )
}
export function AppShell({ children }: { children: ReactNode }) {
  const [open, setOpen] = useState(false)
  useEffect(() => {
    document.body.classList.add('enhanced')
    const escape = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && open) {
        setOpen(false)
        document.querySelector<HTMLButtonElement>('.mobile')?.focus()
      }
    }
    window.addEventListener('keydown', escape)
    if (!open && location.hash) document.getElementById(location.hash.slice(1))?.scrollIntoView()
    return () => window.removeEventListener('keydown', escape)
  }, [open])
  return (
    <div className={open ? 'opened' : ''}>
      <Topbar open={open} toggle={() => setOpen(!open)} />
      {open && (
        <button className="veil" aria-label={tr('Fermer', 'Close')} onClick={() => setOpen(false)} />
      )}
      <Sidebar close={() => setOpen(false)} />
      {children}
    </div>
  )
}
