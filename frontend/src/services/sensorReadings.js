const API_URL =
  import.meta.env.VITE_API_URL ||
  "https://crop-disease-detector-8nqt.onrender.com";

export const SENSOR_STREAM_URL = API_URL.replace(/^http/, "ws") + "/sensor-stream";

export async function getRecentSensorReadings() {
  const response = await fetch(`${API_URL}/api/sensor-readings?limit=20`);
  if (!response.ok) {
    throw new Error(`Could not load sensor readings (${response.status}).`);
  }
  return response.json();
}
