// Override in client/.env.local (see .env.example).
const trimSlash = (url) => url.replace(/\/+$/, "");

export const API_URL = trimSlash(import.meta.env.VITE_API_URL || "http://localhost:8080/hrc");
export const PREDICT_URL = trimSlash(import.meta.env.VITE_PREDICT_URL || "http://127.0.0.1:5000");
