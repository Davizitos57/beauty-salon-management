import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? "http://localhost:8081",
  timeout: 30000,
  withCredentials: true,
  headers: {
    "Content-Type": "application/json",
  },
});

// O backend exige o token CSRF em toda alteração feita com sessão. Os POSTs públicos são
// dispensados e os demais já o informam, então só PATCH, PUT e DELETE precisam disto.
api.interceptors.request.use(async (config) => {
  if (["patch", "put", "delete"].includes(config.method ?? "") && !config.headers.has("X-CSRF-TOKEN")) {
    const { data } = await api.get<{ token: string; headerName: string }>("/csrf");
    config.headers.set(data.headerName, data.token);
  }
  return config;
});

export default api;