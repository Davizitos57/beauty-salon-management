import { useEffect, useState } from 'react'
import type {AppView, ClientView, AdminView, ClientQuestion} from "./types";
import { APPOINTMENTS, CLIENT_QUESTIONS } from "./data";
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

const CLIENT_VIEWS: ClientView[] = ["home", "services", "booking", "questions"];
const ADMIN_VIEWS: AdminView[] = ['admin-dashboard', 'admin-schedule', 'admin-manage-services', 'admin-questions', 'admin-reviews']

const ADMIN_VIEW_KEY = 'salao-admin-view'

export default function App() {
  const [view, setView] = useState<AppView>(() => {
    const savedView = sessionStorage.getItem(ADMIN_VIEW_KEY)
    if (savedView && ADMIN_VIEWS.includes(savedView as AdminView)) {
      return savedView as AdminView
    }
    return 'home'
  })
  const [isAdminLoggedIn, setIsAdminLoggedIn] = useState(false);
  const [restoringSession, setRestoringSession] = useState(true)
  const [selectedService, setSelectedService] = useState<Service | null>(null);
  const [questions, setQuestions] = useState<ClientQuestion[]>(CLIENT_QUESTIONS);
  const [selectedAppointmentId, setSelectedAppointmentId] = useState<string | null>(null);
  const [scheduleDate, setScheduleDate] = useState<string | undefined>(undefined);

  useEffect(() => {
    let mounted = true

    getAdminSession()
      .then(() => {
        if (!mounted) return

        setIsAdminLoggedIn(true)
      })
      .catch(() => {
        if (!mounted) return
        setIsAdminLoggedIn(false)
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
  let popularServices: Service[] | undefined = [];

  const {data: adminServices = [], isLoading: loadingAdminServices, isError: adminServicesError, refetch: refetchAdminServices} = useAdminServices(isAdminLoggedIn);

  popularServices = services.filter((s) => s.popular).slice(0, 3);

  const navigate = (v: AppView) => {
    const nextView: AppView = v === 'admin-login' && isAdminLoggedIn ? 'admin-dashboard' : v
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

  const handleAdminLogin = async (username: string, password: string): Promise<boolean> => {
    let loginRealizado = false

    try {
      await loginAdmin(username, password)
      loginRealizado = true

      await getAdminSession()

      setIsAdminLoggedIn(true)
      navigate('admin-dashboard')

      return true
    }
    catch {
      if (loginRealizado) {
        try {
          await logoutAdmin()
        }
        catch {
        }
      }
      return false
    }
  }

  const handleLogout = async () => {
    try {
      await logoutAdmin()

      setIsAdminLoggedIn(false)
      navigate('home')
    }
    catch {
      window.alert(
        'Não foi possível encerrar a sessão. Tente novamente.'
      )
    }
  }

  const handleAnswerQuestion = (id: string, answer: string) => {
    setQuestions((prev) =>
      prev.map((q) =>
        q.id === id ? { ...q, answer, status: "respondido" as const } : q,
      ),
    );
  };

  const handleAddQuestion = (question: ClientQuestion) => {
    setQuestions((prev) => [...prev, question]);
  };

  const pendingQuestionsCount = questions.filter(
    (q) => q.status === "pendente",
  ).length;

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
    return <Login onLogin={handleAdminLogin} onBack={() => navigate("home")} />;
  }

  if (!isClientView) {
    if (!isAdminLoggedIn) {
      return (
        <Login onLogin={handleAdminLogin} onBack={() => navigate("home")} />
      );
    }

    return (
      <AdminLayout
        currentView={view as AdminView}
        navigate={(v) => navigate(v)}
        onLogout={handleLogout}
        pendingCount={pendingQuestionsCount}
      >
        {view === "admin-dashboard" && (
          <Dashboard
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
        {view === "admin-schedule" && (
          <Schedule
            services={services}
            selectedAppointmentId={selectedAppointmentId}
            onSelectAppointment={setSelectedAppointmentId}
            initialDate={scheduleDate}
            initialView="daily"
          />
        )}
        {view === "admin-manage-services" && (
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
            <ManageServices
              services={adminServices}
              onUpdateServices={() => {
                window.alert(
                  'Esta operação ainda não foi integrada ao backend.'
                )
              }}
            />
          )
        )}
        {view === "admin-questions" && (
          <ClientQuestions
            questions={questions}
            onAnswer={handleAnswerQuestion}
          />
        )}
        {view === "admin-reviews" && <Reviews />}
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
      {view === "questions" && <Questions onSubmit={handleAddQuestion} />}
    </ClientLayout>
  );
}
