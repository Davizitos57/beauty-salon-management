import { useState } from "react";
import type {
  AppView,
  ClientView,
  AdminView,
  ClientQuestion
} from "./types";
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
import { Service } from "./interfaces/Service.ts";
import { Appointment } from "./interfaces/Appointment.ts";

const CLIENT_VIEWS: ClientView[] = ["home", "services", "booking", "questions"];

export default function App() {
  const [view, setView] = useState<AppView>("home");
  const [isAdminLoggedIn, setIsAdminLoggedIn] = useState(false);
  const [selectedService, setSelectedService] = useState<Service | null>(null);
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [questions, setQuestions] = useState<ClientQuestion[]>(CLIENT_QUESTIONS);
  const [selectedAppointmentId, setSelectedAppointmentId] = useState<string | null>(null);

  const { services } = useService([]);
  let popularServices: Service[] | undefined = [];

  popularServices = services.filter((s) => s.popular).slice(0, 3);

  const navigate = (v: AppView) => setView(v);

  const handleServiceSelect = (service: Service) => {
    setSelectedService(service);
    navigate("booking");
  };

  const handleBookingComplete = (appt: Appointment) => {
    setAppointments((prev) => [...prev, appt]);
  };

  const handleAdminLogin = (password: string): boolean => {
    if (password === "admin123") {
      setIsAdminLoggedIn(true);
      navigate("admin-dashboard");
      return true;
    }
    return false;
  };

  const handleLogout = () => {
    setIsAdminLoggedIn(false);
    navigate("home");
  };

  const handleUpdateAppointment = (
    id: string,
    updates: Partial<Appointment>,
  ) => {
    setAppointments((prev) =>
      prev.map((a) => (a.id === id ? { ...a, ...updates } : a)),
    );
  };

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

  // Admin login page (standalone)
  if (view === "admin-login") {
    return <Login onLogin={handleAdminLogin} onBack={() => navigate("home")} />;
  }

  // Admin area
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
            appointments={appointments}
            navigate={(v) => navigate(v)}
            onSelectAppointment={(id) => {
              setSelectedAppointmentId(id);
              navigate("admin-schedule");
            }}
          />
        )}
        {view === "admin-schedule" && (
          <Schedule
            appointments={appointments}
            services={services}
            onUpdateAppointment={handleUpdateAppointment}
            onAddAppointment={(appt) =>
              setAppointments((prev) => [...prev, appt])
            }
            selectedAppointmentId={selectedAppointmentId}
            onSelectAppointment={setSelectedAppointmentId}
          />
        )}
        {view === "admin-manage-services" && (
          <ManageServices services={services} onUpdateServices={() => services} />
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

  // Client area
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
          appointments={appointments}
          onComplete={(appt) => {
            handleBookingComplete(appt);
            setSelectedService(null);
          }}
          onBack={() => navigate("services")}
          onHome={() => navigate("home")}
        />
      )}
      {view === "questions" && <Questions onSubmit={handleAddQuestion} />}
    </ClientLayout>
  );
}
