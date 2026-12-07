import { useEffect, useState } from 'react'
import { useQuestions } from './hooks/useQuestions'
import { useQueryClient } from '@tanstack/react-query'
import type {AppView, ClientView, AdminView} from "./types";
import MySchedule from "./pages/admin/MySchedule";
import MyData from "./pages/admin/MyData";
import Professionals from "./pages/admin/Professionals";
import FirstAccess from "./pages/admin/FirstAccess";
import { allowedViews, resolveView } from './utils/access'
import ClientLayout from "./components/ClientLayout";
import AdminLayout from "./components/AdminLayout";
import Home from "./pages/client/Home";
import Services from "./pages/client/Services";
import Booking from "./pages/client/Scheduling.tsx";
import Questions from "./pages/client/Questions";
import Login from "./pages/admin/Login";
import Dashboard from "./pages/admin/Dashboard";
import Schedule from "./pages/admin/Schedule";
import ManageServices from "./pages/admin/ManageServices";
import ClientQuestions from "./pages/admin/ClientQuestions";
import Reviews from "./pages/admin/Reviews";
import { useService } from "./hooks/useService.ts";
import { useAdminServices } from './hooks/useAdminServices'
import { Service } from "./interfaces/Service.ts";
import { loginAdmin, getAdminSession, logoutAdmin} from './services/auth'
import type { Session } from './services/auth'

const CLIENT_VIEWS: ClientView[] = ["home", "services", "booking", "questions"];
const ADMIN_VIEWS: AdminView[] = ['admin-dashboard', 'admin-schedule', 'admin-manage-services', 'admin-questions', 'admin-reviews', 'admin-my-schedule', 'admin-professionals', 'admin-my-data']

const ADMIN_VIEW_KEY = 'salao-admin-view'

// dados do site público, iguais para qualquer visitante
const PUBLIC_QUERIES = ['service-data', 'public-reviews']

export default function App() {
  const [view, setView] = useState<AppView>(() => {
    const savedView = sessionStorage.getItem(ADMIN_VIEW_KEY)
    if (savedView && ADMIN_VIEWS.includes(savedView as AdminView)) {
      return savedView as AdminView
    }
    return 'home'
  })
  const [session, setSession] = useState<Session | null>(null);
  const isLoggedIn = session !== null
  const hasPanelAccess = session !== null && !session.mustChangePassword
  const isAdmin = hasPanelAccess && session.role === 'ADMIN'
  const [loginNotice, setLoginNotice] = useState('')
  const [restoringSession, setRestoringSession] = useState(true)
  const [selectedService, setSelectedService] = useState<Service | null>(null);
  const [selectedAppointmentId, setSelectedAppointmentId] = useState<string | null>(null);
  const [scheduleDate, setScheduleDate] = useState<string | undefined>(undefined);

  const queryClient = useQueryClient()
  const {
    data: questions = [],
    isLoading: loadingQuestions,
    isError: questionsError,
    refetch: refetchQuestions,
  } = useQuestions(hasPanelAccess)

  useEffect(() => {
    let mounted = true

    getAdminSession()
      .then((restored) => {
        if (!mounted) return

        setSession(restored)
      })
      .catch(() => {
        if (!mounted) return
        setSession(null)
        sessionStorage.removeItem(ADMIN_VIEW_KEY)
      })
      .finally(() => {
        if (mounted) {
          setRestoringSession(false)
        }
      })
    return () => {
      mounted = false
    }
  }, [])

  const { services } = useService([]);
  const {data: adminServices = [], isLoading: loadingAdminServices, isError: adminServicesError, refetch: refetchAdminServices} = useAdminServices(isAdmin);
  const popularServices = services.filter((s) => s.popular).slice(0, 3);

  const navigate = (v: AppView) => {
    const nextView: AppView = v === 'admin-login' && isLoggedIn ? 'admin-dashboard' : v
    setView(nextView)

    if (ADMIN_VIEWS.includes(nextView as AdminView)) {
      sessionStorage.setItem(ADMIN_VIEW_KEY, nextView)
    }
    else {
      sessionStorage.removeItem(ADMIN_VIEW_KEY)
    }
  }

  const handleServiceSelect = (service: Service) => {
    setSelectedService(service);
    navigate("booking");
  };

  // o próximo usuário não pode ver o que ficou em cache do anterior
  const clearPrivateData = async () => {
    const filters = {
      predicate: (query: { queryKey: readonly unknown[] }) =>
        !PUBLIC_QUERIES.includes(String(query.queryKey[0])),
    }
    await queryClient.cancelQueries(filters)
    queryClient.removeQueries(filters)
  }

  const handleAdminLogin = async (username: string, password: string): Promise<boolean> => {
    let loginRealizado = false

    try {
      await loginAdmin(username, password)
      loginRealizado = true

      const logged = await getAdminSession()
      await clearPrivateData()

      setLoginNotice('')
      setSession(logged)
      setView('admin-dashboard')
      sessionStorage.setItem(ADMIN_VIEW_KEY, 'admin-dashboard')

      return true
    }
    catch {
      if (loginRealizado) {
        try {
          await logoutAdmin()
        }
        catch {
          // A tentativa de encerrar a sessão falhou.
        }
      }
      return false
    }
  }

  const handleLogout = async () => {
    try {
      await logoutAdmin()
      setSession(null)
      navigate('home')
      await clearPrivateData()
    }
    catch {
      window.alert(
        'Não foi possível encerrar a sessão. Tente novamente.'
      )
    }
  }

  // o backend já encerrou a sessão (senha ou e-mail mudaram)
  const handleSessionEnded = (notice: string) => {
    setLoginNotice(notice)
    setSession(null)
    navigate('admin-login')
    setView('admin-login')
    void clearPrivateData()
  }

  const pendingQuestionsCount = hasPanelAccess ? questions.filter((q) => q.status === 'PENDING').length : 0
  const isClientView = CLIENT_VIEWS.includes(view as ClientView);

  if (restoringSession && !isClientView) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <p className="text-muted-foreground">
          Restaurando sessão...
        </p>
      </div>
    )
  }

  if (view === "admin-login") {
    return <Login notice={loginNotice} onLogin={handleAdminLogin} onBack={() => navigate("home")} />;
  }

  if (!isClientView) {
    if (!session) {
      return (
        <Login notice={loginNotice} onLogin={handleAdminLogin} onBack={() => navigate("home")} />
      );
    }

    if (session.mustChangePassword) {
      return (
        <FirstAccess
          name={session.name}
          onLogout={handleLogout}
          onChanged={() => handleSessionEnded('Senha alterada. Entre com a nova senha.')}
        />
      )
    }

    const hasProfile = session.professionalId != null
    const adminView = resolveView(view as AdminView, session.role, hasProfile)
    const professional =
      session.role === 'PROFESSIONAL' && session.professionalId
        ? { id: session.professionalId, serviceIds: session.serviceIds }
        : undefined

    return (
      <AdminLayout
        currentView={adminView}
        views={allowedViews(session.role, hasProfile)}
        professionalName={professional ? session.name : undefined}
        navigate={(v) => navigate(v)}
        onLogout={handleLogout}
        pendingCount={pendingQuestionsCount}
      >
        {adminView === "admin-dashboard" && (
          <Dashboard
            professional={!isAdmin}
            navigate={(v) => navigate(v)}
            onOpenSchedule={(date) => {
              setScheduleDate(date);
              setSelectedAppointmentId(null);
              navigate("admin-schedule");
            }}
            onSelectAppointment={(id, date) => {
              setScheduleDate(date);
              setSelectedAppointmentId(id);
              navigate("admin-schedule");
            }}
          />
        )}
        {adminView === "admin-schedule" && (
          <Schedule
            professional={professional}
            services={services}
            selectedAppointmentId={selectedAppointmentId}
            onSelectAppointment={setSelectedAppointmentId}
            initialDate={scheduleDate}
            initialView="daily"
          />
        )}
        {adminView === "admin-manage-services" && (
          loadingAdminServices ? (
            <p className="p-6 text-muted-foreground">
              Carregando serviços...
            </p>
          ) : adminServicesError ? (
            <div className="p-6">
              <p className="text-destructive mb-3">
                Não foi possível carregar os serviços.
              </p>

              <button
                type="button"
                onClick={() => void refetchAdminServices()}
                className="text-primary underline"
              >
                Tentar novamente
              </button>
            </div>
          ) : (
            <ManageServices services={adminServices} />
          )
        )}
        {adminView === "admin-questions" && (
          <ClientQuestions
            questions={questions}
            loading={loadingQuestions}
            loadError={questionsError}
            onRetry={() => void refetchQuestions()}
          />
        )}
        {adminView === "admin-reviews" && <Reviews title={isAdmin ? undefined : "Minhas avaliações"} />}
        {adminView === "admin-my-schedule" && <MySchedule />}
        {adminView === "admin-professionals" && (
          <Professionals
            ownId={session.professionalId}
            services={isAdmin ? adminServices : services}
            readOnly={!isAdmin}
          />
        )}
        {adminView === "admin-my-data" && (
          <MyData
            onSessionEnded={handleSessionEnded}
            onSaved={() => void getAdminSession().then(setSession)}
          />
        )}
      </AdminLayout>
    );
  }

  return (
    <ClientLayout
      currentView={view as ClientView}
      navigate={(v) => navigate(v)}
      onAdminClick={() => navigate("admin-login")}
    >
      {view === "home" && (
        <Home
          navigate={(v) => navigate(v)}
          onServiceSelect={handleServiceSelect}
          popularServices={popularServices}
        />
      )}
      {view === "services" && (
        <Services services={services} onSelect={handleServiceSelect} />
      )}
      {view === "booking" && (
        <Booking
          services={services}
          initialService={selectedService}
          onComplete={() => setSelectedService(null)}
          onBack={() => navigate("services")}
          onHome={() => navigate("home")}
        />
      )}
      {view === "questions" && <Questions />}
    </ClientLayout>
  );
}
