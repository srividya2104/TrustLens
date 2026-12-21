import axios from "axios";

// Shared Axios client talking ONLY to the TrustLens Spring Boot backend.
// Never store external API keys in frontend code or VITE_* env vars.
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api",
  headers: {
    "Content-Type": "application/json",
  },
  timeout: 90000, // Allows multi-API claim extraction + evidence search to finish
});

// Attach JWT from sessionStorage to every outgoing authenticated request.
api.interceptors.request.use(
  (config) => {
    const token = sessionStorage.getItem("trustlens_token");
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Clear expired/invalid session on 401 from protected endpoints.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const reqUrl = error.config?.url || "";
    const isAuthCall = reqUrl.includes("/auth/login") || reqUrl.includes("/auth/register");

    if (status === 401 && !isAuthCall) {
      sessionStorage.removeItem("trustlens_token");
      sessionStorage.removeItem("trustlens_user");
      if (window.location.pathname !== "/login" && window.location.pathname !== "/") {
        window.location.href = "/login";
      }
    }
    return Promise.reject(error);
  }
);

export function getApiErrorMessage(error, fallback = "Something went wrong. Please try again.") {
  if (error.response?.data?.message) {
    return error.response.data.message;
  }
  if (error.code === "ECONNABORTED") {
    return "The request timed out. Please try again.";
  }
  if (!error.response) {
    return "Cannot connect to the TrustLens backend server. Make sure Spring Boot is running on port 8080.";
  }
  return fallback;
}

export default api;
