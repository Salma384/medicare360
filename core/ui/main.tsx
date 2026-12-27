import { createRoot } from 'react-dom/client'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AppShell, host, page, role } from './shell'
import { Doctor, Finance, Lab, Nurse, Patient, Pharmacy } from './spaces'
import { Dashboard } from './report'
import { Users, MessagesSquare } from 'lucide-react'
import './workspace.css'

const icon = document.getElementById('session-icon')
if (icon) createRoot(icon).render(page === 'waiting' ? <Users /> : <MessagesSquare />)

const screens: Record<string, () => React.JSX.Element> = {
  ADMIN: Dashboard,
  MEDECIN: Doctor,
  PATIENT: Patient,
  INFIRMIER: Nurse,
  PHARMACIEN: Pharmacy,
  LABORANTIN: Lab,
  COMPTABLE: Finance,
}
const Screen = page === 'dashboard' ? Dashboard : page === 'home' ? screens[role] : null
createRoot(host).render(
  <QueryClientProvider client={new QueryClient()}>
    <AppShell>
      {Screen && (
        <main className="space">
          <Screen />
        </main>
      )}
    </AppShell>
  </QueryClientProvider>,
)
