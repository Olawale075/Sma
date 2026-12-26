import { useEffect, useState } from "react";
import {
  FaTemperatureHigh,
  FaTint,
  FaWater,
} from "react-icons/fa";

import SensorCard from "./SensorCard";
import {
  getRecentSensorReadings,
  SENSOR_STREAM_URL,
} from "../../services/sensorReadings";

const sensorDefinitions = [
  {
    key: "temperature",
    title: "Ambient Temperature",
    unit: "°C",
    icon: <FaTemperatureHigh />,
  },
  {
    key: "humidity",
    title: "Air Humidity",
    unit: "%",
    icon: <FaTint />,
  },
  {
    key: "soilMoisture",
    title: "Soil Moisture",
    unit: "%",
    icon: <FaWater />,
  },
];

function mergeReadings(current, incoming) {
  const uniqueReadings = new Map();
  [...current, ...incoming].forEach((reading) => {
    const key = reading.id ?? `${reading.deviceId}-${reading.receivedAt}`;
    if (!uniqueReadings.has(key)) {
      uniqueReadings.set(key, reading);
    }
  });
  return [...uniqueReadings.values()]
    .sort((left, right) => new Date(right.receivedAt) - new Date(left.receivedAt))
    .slice(0, 20);
}

function formatTimestamp(timestamp) {
  if (!timestamp) return "Time unavailable";
  const date = new Date(timestamp);
  return Number.isNaN(date.getTime()) ? "Time unavailable" : date.toLocaleString();
}

function SensorGrid() {
  const [readings, setReadings] = useState([]);
  const [connectionState, setConnectionState] = useState("Connecting");
  const [loadError, setLoadError] = useState("");
  const [now, setNow] = useState(0);

  useEffect(() => {
    let active = true;
    let reconnectTimer;
    let socket;
    const initialClock = window.setTimeout(() => setNow(Date.now()), 0);
    const clock = window.setInterval(() => setNow(Date.now()), 10_000);

    getRecentSensorReadings()
      .then((recentReadings) => {
        if (active) {
          setReadings((current) => mergeReadings(current, recentReadings));
        }
      })
      .catch((error) => {
        if (active) setLoadError(error.message);
      });

    function connect() {
      if (!active) return;
      socket = new WebSocket(SENSOR_STREAM_URL);

      socket.onopen = () => {
        if (!active) return;
        setConnectionState("Connected");
        socket.send(JSON.stringify({ type: "subscribe" }));
      };

      socket.onmessage = (event) => {
        if (!active) return;
        try {
          const message = JSON.parse(event.data);
          if (message.type === "sensor_reading") {
            setReadings((current) => mergeReadings(current, [message]));
            setLoadError("");
          } else if (message.type === "error") {
            setLoadError(message.message || "The sensor stream returned an error.");
          }
        } catch {
          setLoadError("Received an invalid message from the sensor stream.");
        }
      };

      socket.onclose = () => {
        if (!active) return;
        setConnectionState("Reconnecting");
        reconnectTimer = window.setTimeout(connect, 5000);
      };

      socket.onerror = () => socket.close();
    }

    connect();
    return () => {
      active = false;
      window.clearTimeout(reconnectTimer);
      window.clearTimeout(initialClock);
      window.clearInterval(clock);
      if (socket) {
        socket.onclose = null;
        socket.close();
      }
    };
  }, []);

  const latestReading = readings[0];
  const hasRecentReading =
    latestReading &&
    now > 0 &&
    now - new Date(latestReading.receivedAt).getTime() < 60_000;
  const sensorStatus = hasRecentReading ? "LIVE" : latestReading ? "STALE" : "WAITING";
  const statusColor = hasRecentReading
    ? "bg-green-100 text-green-700"
    : "bg-gray-100 text-gray-600";
  const statusDotColor = hasRecentReading ? "bg-green-500 animate-pulse" : "bg-gray-400";

  return (
    <section>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-lg font-semibold text-gray-900">Live Sensor Data</h2>
        <p className="text-sm text-gray-500">WebSocket: {connectionState}</p>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2 xl:grid-cols-3">
        {sensorDefinitions.map((sensor) => {
          const value = latestReading?.[sensor.key];
          return (
            <SensorCard
              key={sensor.key}
              icon={sensor.icon}
              title={sensor.title}
              value={value == null ? "--" : Number(value).toFixed(1)}
              unit={sensor.unit}
              footerLeft={
                latestReading
                  ? `Updated: ${formatTimestamp(latestReading.receivedAt)}`
                  : "Waiting for ESP32 data"
              }
              footerRight={latestReading?.deviceId || "ESP32"}
              status={sensorStatus}
              statusColor={statusColor}
              statusDotColor={statusDotColor}
            />
          );
        })}
      </div>

      <div className="mt-6 overflow-x-auto rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="mb-4 flex items-center justify-between">
          <h3 className="font-semibold text-gray-900">Recent readings</h3>
          <span className="text-xs text-gray-500">Saved to the database</span>
        </div>
        {loadError && <p className="mb-3 text-sm text-red-600">{loadError}</p>}
        {readings.length === 0 ? (
          <>
            <p className="text-sm text-gray-500">
              No readings received yet. Connect the ESP32 to{" "}
              <code className="break-all">{SENSOR_STREAM_URL}</code>.
            </p>
            <p className="mt-2 text-xs text-gray-500">
              Send JSON with <code>temperature</code>, <code>humidity</code>,{" "}
              <code>soilMoisture</code>, and optionally the registered{" "}
              <code>deviceId</code> (MAC address).
            </p>
          </>
        ) : (
          <table className="w-full min-w-[640px] text-left text-sm">
            <thead className="border-b text-gray-500">
              <tr>
                <th className="pb-3 pr-4 font-medium">Received</th>
                <th className="pb-3 pr-4 font-medium">Device</th>
                <th className="pb-3 pr-4 font-medium">Temperature</th>
                <th className="pb-3 pr-4 font-medium">Humidity</th>
                <th className="pb-3 font-medium">Soil moisture</th>
              </tr>
            </thead>
            <tbody>
              {readings.map((reading) => (
                <tr key={reading.id ?? reading.receivedAt} className="border-b last:border-0">
                  <td className="py-3 pr-4">{formatTimestamp(reading.receivedAt)}</td>
                  <td className="py-3 pr-4">{reading.deviceId || "ESP32"}</td>
                  <td className="py-3 pr-4">{reading.temperature} °C</td>
                  <td className="py-3 pr-4">{reading.humidity} %</td>
                  <td className="py-3">{reading.soilMoisture} %</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}

export default SensorGrid;
