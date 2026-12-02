import api from "./api";

interface CsrfToken {
  token: string;
  headerName: string;
}

interface AdminSession {
  username: string;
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

export async function getAdminSession(): Promise<AdminSession> {
  const response = await api.get<AdminSession>("/auth/me");
  const session = response.data;

  if (!session || typeof session.username !== "string" || !session.username.trim()) {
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