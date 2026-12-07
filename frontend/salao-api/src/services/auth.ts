import api from "./api";

interface CsrfToken {
  token: string;
  headerName: string;
}

export type UserRole = "ADMIN" | "PROFESSIONAL";

export interface Session {
  username: string;
  role: UserRole;
  name: string;
  /** null só para a conta de emergência do ambiente */
  professionalId: string | null;
  /** Serviços que a profissional atende; vazio para o admin */
  serviceIds: string[];
  /** true enquanto a conta usa a senha padrão */
  mustChangePassword?: boolean;
}

export async function getCsrfToken(): Promise<CsrfToken> {
  const response = await api.get<CsrfToken>("/csrf");
  return response.data;
}

export async function loginAdmin(username: string, password: string): Promise<void> {
  const csrf = await getCsrfToken();

  const credentials = new URLSearchParams({
    username,
    password,
  });

  await api.post("/auth/login", credentials, {
    headers: {
      "Content-Type": "application/x-www-form-urlencoded",
      [csrf.headerName]: csrf.token,
    },
  });

  await getCsrfToken();
}

export async function getAdminSession(): Promise<Session> {
  const response = await api.get<Session>("/auth/me");
  const session = response.data;

  if (!session || typeof session.username !== "string" || !session.username.trim() ||
    (session.role !== "ADMIN" && session.role !== "PROFESSIONAL")) {
    throw new Error("Sessão administrativa inválida ou expirada");
  }

  return session;
}

export async function logoutAdmin(): Promise<void> {
  const csrf = await getCsrfToken();

  await api.post("/auth/logout", null, {
    headers: {
      [csrf.headerName]: csrf.token,
    },
  });
}