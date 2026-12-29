import { API_URL, API_WS_URL } from "./api";

export const SENSOR_STREAM_URL = `${API_WS_URL}/sensor-stream`;

export async function getRecentSensorReadings() {
  const response = await fetch(`${API_URL}/api/sensor-readings?limit=20`);
  if (!response.ok) {
    throw new Error(`Could not load sensor readings (${response.status}).`);
  }
  return response.json();
}
