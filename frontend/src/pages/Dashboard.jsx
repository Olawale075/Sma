import { useRef, useState } from "react";

import Sidebar from "../components/dashboard/Sidebar";
import Topbar from "../components/dashboard/Topbar";
import StatsCards from "../components/dashboard/StatsCards";
import RecentAlerts from "../components/dashboard/RecentAlerts";
import AIInsight from "../components/dashboard/AIInsight";
import CameraStream from "../components/sensors/CameraStream";
import SensorGrid from "../components/sensors/SensorGrid";

function Dashboard() {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  // Sensor connection state
  const [sensorConnected, setSensorConnected] = useState(false);
  
  const cameraRef = useRef(null);

  return (
    <div className="flex min-h-screen bg-[#f7f7f1]">

      <Sidebar
        sidebarOpen={sidebarOpen}
        setSidebarOpen={setSidebarOpen}
        sensorConnected={sensorConnected}
        cameraRef={cameraRef}
      />

      <main className="flex-1 lg:ml-72 p-6 md:p-8">

        <Topbar setSidebarOpen={setSidebarOpen} />

        <StatsCards />

        <div className="mt-8">
          <SensorGrid />
        </div>

        <div className="grid lg:grid-cols-3 gap-8 mt-8">

          <div className="lg:col-span-2">
            <CameraStream
              ref={cameraRef}
              setSensorConnected={setSensorConnected}
            />
          </div>

          <div>
            <RecentAlerts />
            <AIInsight />
          </div>

        </div>

      </main>

    </div>
  );
}

export default Dashboard;