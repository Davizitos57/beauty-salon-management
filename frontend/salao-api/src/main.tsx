import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App'
import ClientLayout from './components/ClientLayout'
import AppointmentAction from './pages/client/appointment-action/AppointmentAction'
import ReviewPage from './pages/client/review/ReviewPage'
import './index.css'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'

const client = new QueryClient()

const isActionRoute = window.location.pathname
  .replace(/\/+$/, '')
  .endsWith('/agendamento/acao')
const isReviewRoute = window.location.pathname
  .replace(/\/+$/, '')
  .endsWith('/avaliacao')
const token = new URLSearchParams(window.location.search).get('token')

const goHome = () => window.location.assign('/')

ReactDOM.createRoot(document.getElementById('root')!).render(
  <QueryClientProvider client={client}>
    <React.StrictMode>
      {isActionRoute ? (
        <ClientLayout currentView="home" navigate={goHome} onAdminClick={goHome}>
          <AppointmentAction token={token} />
        </ClientLayout>
      ) : isReviewRoute ? (
        <ClientLayout currentView="home" navigate={goHome} onAdminClick={goHome}>
          <ReviewPage token={token} />
        </ClientLayout>
      ) : (
        <App />
      )}
    </React.StrictMode>
  </QueryClientProvider>
)
