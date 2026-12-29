export const API_URL = (
  import.meta.env.VITE_API_URL || "https://farmereyes.onrender.com"
).replace(/\/+$/, "");

export const API_WS_URL = API_URL.replace(/^http/, "ws");
