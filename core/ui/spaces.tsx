import { useState, type ReactNode } from 'react'
import {
  CalendarDays,
  Users,
  CheckCircle2,
  Video,
  Zap,
  Folder,
  FileText,
  History,
  CreditCard,
  MessageCircle,
  UserRound,
  ClipboardList,
  HeartPulse,
  Clock,
  Pill,
  Layers,
  TriangleAlert,
  FlaskConical,
  Box,
  Coins,
  Shield,
  ChartColumn,
  Activity,
  ChevronRight,
  type LucideIcon,
} from 'lucide-react'
import {
  Button,
  Card,
  MetricCard,
  EmptyState,
  Lookup,
  DataTable,
  StatusBadge,
  Loader,
  ErrorState,
  base,
  tr,
  en,
} from './components'
import { waiting, role, user, dashboard } from './shell'
import { useReport, money, ChartCard } from './report'

const date = new Date().toLocaleDateString(en ? 'en-GB' : 'fr-FR', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  year: 'numeric',
})
function Heading({
  title,
  subtitle,
  children,
}: {
  title: string
  subtitle?: string
  children?: ReactNode
}) {
  return (
    <div className="heading">
      <div>
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {children}
    </div>
  )
}
function Group({ text }: { text: string }) {
  return (
    <div className="list">
      {text.split('|').map((x) => (
        <div key={x}>
          <span>{x}</span>
          <StatusBadge>{tr('Indisponible', 'Unavailable')}</StatusBadge>
        </div>
      ))}
    </div>
  )
}
function Tabs({ names }: { names: string }) {
  const [index, select] = useState(0)
  const labels = names.split('|')
  return (
    <>
      <div className="tabs">
        {labels.map((name, i) => (
          <Button key={name} aria-pressed={index === i} onClick={() => select(i)}>
            {name}
          </Button>
        ))}
      </div>
      <EmptyState text={labels[index] + tr(' • source indisponible', ' • source unavailable')} />
    </>
  )
}
function Records() {
  return (
    <Card title={tr('Accès rapides', 'Quick access')} id="patients" icon={Zap}>
      <Lookup label={tr('Dossiers patients', 'Patient records')} icon={Folder} path="dossiers" />
      {role === 'MEDECIN' && (
        <Lookup label={tr('Prescriptions', 'Prescriptions')} icon={FileText} path="ordonnances" />
      )}
      <Lookup
        label={tr('Historique des consultations', 'Visit history')}
        icon={History}
        path="historique"
      />
      <Lookup label={tr('Pièces jointes', 'Attachments')} icon={FileText} path="pieces" />
    </Card>
  )
}
function Table({
  title,
  columns,
  icon,
  id,
}: {
  title: string
  columns: string
  icon: LucideIcon
  id: string
}) {
  return (
    <Card title={title} icon={icon} id={id} style="table-panel">
      <DataTable columns={columns.split('|')} />
    </Card>
  )
}
export function Doctor() {
  return (
    <>
      <Heading title={tr('Mon espace médecin', 'Physician workspace')} subtitle={date}>
        <a className="btn primary" href="#visits">
          <CalendarDays />
          {tr('Voir mon agenda', 'View schedule')}
        </a>
      </Heading>
      <div className="metrics">
        <MetricCard title={tr('Rendez-vous aujourd’hui', 'Appointments today')} icon={CalendarDays} />
        <MetricCard title={tr('Patients en attente', 'Waiting patients')} icon={Users} />
        <MetricCard title={tr('Consultations terminées', 'Completed visits')} icon={CheckCircle2} />
      </div>
      <div className="split">
        <div className="stack">
          <Table
            title={tr('Agenda du jour', 'Today’s schedule')}
            icon={CalendarDays}
            id="visits"
            columns={tr(
              'Heure|Patient|Type de consultation|Statut|Action',
              'Time|Patient|Visit type|Status|Action',
            )}
          />
          <div id="activity">
            <ChartCard title={tr('Activité de la semaine', 'Weekly activity')} />
          </div>
        </div>
        <div className="stack">
          <Card title={tr('Téléconsultation', 'Remote consultation')} icon={Video}>
            <p>{tr('Salle d’attente', 'Waiting room')}</p>
            <EmptyState />
            <a className="btn primary block-link" href="#doctor-queue">
              {tr('Gérer la file', 'Manage queue')}
            </a>
          </Card>
          <Card title={tr('Prochain rendez-vous', 'Next appointment')} icon={Clock}>
            <EmptyState />
          </Card>
          <Records />
        </div>
      </div>
    </>
  )
}
export function Patient() {
  return (
    <>
      <Heading
        title={tr('Mon espace patient', 'Patient workspace')}
        subtitle={tr('Bonjour ', 'Welcome ') + user}
      />
      <div className="split">
        <div className="stack">
          <Card title={tr('Mon prochain rendez-vous', 'Next appointment')} icon={Video}>
            <div className="appointment">
              <CalendarDays />
              <div>
                <strong>{tr('Téléconsultation', 'Remote consultation')}</strong>
                <p>
                  {tr(
                    'Consultez vos rendez-vous autorisés dans la salle d’attente.',
                    'Check authorized appointments in the waiting room.',
                  )}
                </p>
              </div>
              <a className="btn primary" href={waiting}>
                <Video />
                {tr('Salle d’attente', 'Waiting room')}
              </a>
            </div>
          </Card>
          <Card
            title={tr('Mes prochains rendez-vous', 'Upcoming appointments')}
            icon={CalendarDays}
            id="visits"
          >
            <EmptyState />
          </Card>
          <Card title={tr('Mes documents médicaux', 'Medical documents')} icon={Folder} id="documents">
            <Tabs names={tr('Ordonnances|Résultats|Documents', 'Prescriptions|Results|Documents')} />
          </Card>
        </div>
        <div className="stack">
          <Card title={tr('Mes factures', 'Invoices')} icon={CreditCard} id="bills">
            <EmptyState />
          </Card>
          <Card title={tr('Mes messages', 'Messages')} icon={MessageCircle}>
            <EmptyState />
          </Card>
          <a className="panel row" href={base + '/profil'}>
            <UserRound />
            {tr('Mon profil', 'Profile')}
            <ChevronRight />
          </a>
        </div>
      </div>
    </>
  )
}
export function Nurse() {
  return (
    <>
      <Heading title={tr('Espace infirmier', 'Nursing workspace')} />
      <div className="metrics" id="schedule">
        <MetricCard title={tr('Mon service', 'Department')} icon={CalendarDays} />
        <MetricCard title={tr('Transmission', 'Handover')} icon={FileText} />
        <MetricCard title={tr('Patients assignés', 'Assigned patients')} icon={Users} />
        <MetricCard title={tr('Soins planifiés', 'Planned care')} icon={ClipboardList} />
        <MetricCard title={tr('Soins réalisés', 'Completed care')} icon={CheckCircle2} />
      </div>
      <div className="split">
        <div className="stack">
          <Table
            id="care"
            title={tr('Liste de soins prioritaire', 'Priority care')}
            icon={ClipboardList}
            columns={tr(
              'Heure|Patient|Chambre|Soin|Statut|Action',
              'Time|Patient|Room|Care|Status|Action',
            )}
          />
          <Records />
        </div>
        <div className="stack">
          <Card
            id="vitals"
            title={tr('Observations et constantes', 'Observations and vitals')}
            icon={HeartPulse}
          >
            <Tabs names={tr('Constantes|Observations', 'Vitals|Observations')} />
          </Card>
          <Card title={tr('Prochains soins', 'Upcoming care')} icon={Clock}>
            <EmptyState />
          </Card>
        </div>
      </div>
      <Card title={tr('Chronologie des soins', 'Care timeline')} icon={Clock}>
        <EmptyState />
      </Card>
    </>
  )
}
export function Pharmacy() {
  const { data, isPending, isError } = useReport()
  return (
    <>
      <Heading
        title={tr('Espace pharmacie', 'Pharmacy workspace')}
        subtitle={tr(
          'Gestion des stocks, des lots et des délivrances',
          'Inventory, lots and dispensing',
        )}
      />
      <div className="metrics" id="dispensing">
        <MetricCard icon={Layers} title={tr('Stock total', 'Total inventory')} />
        <MetricCard icon={CalendarDays} title={tr('Péremptions à venir', 'Expiring soon')} />
        <MetricCard icon={Pill} title={tr('Délivrances en attente', 'Pending dispensing')} />
        <MetricCard
          icon={TriangleAlert}
          title={tr('Ruptures de stock', 'Stock-outs')}
          value={data?.stock}
        />
      </div>
      <div className="split">
        <Table
          id="stock"
          title={tr('État des stocks', 'Inventory')}
          icon={Box}
          columns={tr(
            'Produit|Lot|Quantité actuelle|Péremption|État',
            'Product|Lot|Quantity|Expiry|Status',
          )}
        />
        <div className="stack">
          <Card
            id="alerts"
            title={tr('Alertes de stock', 'Stock alerts')}
            icon={TriangleAlert}
            action={<a href={dashboard}>{tr('Voir tout', 'View all')}</a>}
          >
            {isPending ? (
              <Loader />
            ) : isError ? (
              <ErrorState />
            ) : data?.stock ? (
              <a href={dashboard + '#stock-details'}>
                {data.stock} {tr('ruptures', 'stock-outs')}
              </a>
            ) : (
              <EmptyState empty={data?.stock === 0} />
            )}
          </Card>
          <ChartCard title={tr('Évolution du stock', 'Stock trend')} />
        </div>
      </div>
    </>
  )
}
export function Lab() {
  return (
    <>
      <Heading title={tr('Espace laboratoire', 'Laboratory workspace')} />
      <div className="split lab">
        <div className="stack">
          <div className="metrics">
            <MetricCard icon={ClipboardList} title={tr('Demandes en attente', 'Pending requests')} />
            <MetricCard icon={FlaskConical} title={tr('Analyses en cours', 'In progress')} />
            <MetricCard icon={CheckCircle2} title={tr('Résultats validés', 'Validated results')} />
          </div>
          <Table
            id="requests"
            title={tr('Demandes d’analyses récentes', 'Recent test requests')}
            icon={FileText}
            columns={tr(
              'N° demande|Patient|Catégorie|Date|Statut|Action',
              'Request|Patient|Category|Date|Status|Action',
            )}
          />
          <ChartCard title={tr('Activité hebdomadaire', 'Weekly activity')} />
        </div>
        <div className="stack">
          <Card title={tr('À traiter aujourd’hui', 'Today’s tasks')} icon={CalendarDays}>
            <Group
              text={tr('Réception|Prélèvements|Analyses|Validation', 'Intake|Samples|Tests|Validation')}
            />
          </Card>
          <Card title={tr('Suivi des prélèvements', 'Sample tracking')} id="samples" icon={Activity}>
            <EmptyState />
          </Card>
          <Card title={tr('File de validation', 'Validation queue')} id="results" icon={ClipboardList}>
            <EmptyState />
          </Card>
        </div>
      </div>
    </>
  )
}
export function Finance() {
  const { data, isPending, isError } = useReport()
  return (
    <>
      <Heading title={tr('Espace comptabilité', 'Accounting workspace')}>
        <a className="btn" href={dashboard}>
          <CalendarDays />
          {tr('Changer de période', 'Change period')}
        </a>
      </Heading>
      <div className="metrics">
        <MetricCard icon={Coins} title={tr('Chiffre d’affaires', 'Revenue')} value={money(data)} />
        <MetricCard icon={FileText} title={tr('Factures émises', 'Invoices issued')} />
        <MetricCard icon={CreditCard} title={tr('Paiements en attente', 'Pending payments')} />
        <MetricCard icon={Shield} title={tr('Remboursements', 'Reimbursements')} />
      </div>
      {isError ? <ErrorState /> : isPending ? <Loader /> : null}
      <div className="split">
        <div id="payments">
          <ChartCard title={tr('Évolution du chiffre d’affaires', 'Revenue trend')} />
        </div>
        <div id="insurance">
          <ChartCard title={tr('Répartition des paiements', 'Payment breakdown')} />
        </div>
      </div>
      <Card
        title={tr('Dernières factures', 'Latest invoices')}
        icon={ChartColumn}
        id="bills"
        action={
          <div className="downloads">
            <a className="btn" href={dashboard + '?export=pdf'}>
              {tr('Rapport PDF', 'PDF report')}
            </a>
            <a className="btn primary" href={dashboard + '?export=xlsx'}>
              {tr('Rapport Excel', 'Excel report')}
            </a>
          </div>
        }
      >
        <DataTable
          columns={tr(
            'N° facture|Patient|Montant|Statut|Date d’émission|Action',
            'Invoice|Patient|Amount|Status|Issue date|Action',
          ).split('|')}
        />
      </Card>
    </>
  )
}
