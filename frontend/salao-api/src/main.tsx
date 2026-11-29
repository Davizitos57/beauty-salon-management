import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App'
import ClientLayout from './components/ClientLayout'
import AppointmentAction from './pages/client/appointment-action/AppointmentAction'
import './index.css'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'

const client = new QueryClient()

const isActionRoute = window.location.pathname
  .replace(/\/+$/, '')
  .endsWith('/agendamento/acao')
const token = new URLSearchParams(window.location.search).get('token')

const goHome = () => window.location.assign('/')

ReactDOM.createRoot(document.getElementById('root')!).render(
  <QueryClientProvider client={client}>
    <React.StrictMode>
      {isActionRoute ? (
        <ClientLayout currentView="home" navigate={goHome} onAdminClick={goHome}>
          <AppointmentAction token={token} />
        </ClientLayout>
      ) : (
        <App />
      )}
    </React.StrictMode>
  </QueryClientProvider>
)
