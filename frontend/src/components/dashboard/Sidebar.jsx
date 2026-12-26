import { useEffect, useState } from "react";
import {
  FaBroadcastTower,
  FaCog,
  FaHome,
  FaPlusCircle,
  FaSeedling,
  FaSignOutAlt,
  FaTimes,
  FaUser,
} from "react-icons/fa";
import { NavLink } from "react-router-dom";

import BrandMark from "../BrandMark";
import { logout } from "../../services/auth";

const menuItems = [
  { title: "Overview", icon: <FaHome />, path: "/dashboard" },
  { title: "Disease detection", icon: <FaSeedling />, path: "/detect" },
  { title: "Sensor monitoring", icon: <FaBroadcastTower />, path: "/sensors" },
  { title: "Farmer profile", icon: <FaUser />, path: "/profile" },
  { title: "Settings", icon: <FaCog />, path: "/settings" },
];

function Sidebar({ sidebarOpen, setSidebarOpen, sensorConnected, cameraRef }) {
  const [user, setUser] = useState(null);

  useEffect(() => {
    const loadUser = () => {
      const storedUser = localStorage.getItem("user");
      if (!storedUser) {
        setUser(null);
        return;
      }

      try {
        setUser(JSON.parse(storedUser));
      } catch (error) {
        console.error("Failed to parse stored user:", error);
        setUser(null);
      }
    };

    loadUser();
    window.addEventListener("userUpdated", loadUser);
    return () => window.removeEventListener("userUpdated", loadUser);
  }, []);

  const displayName =
    user?.name || user?.fullName || user?.firstName || user?.username || "Farmer";

  async function handleLogout() {
    try {
      await logout();
      window.location.href = "/login";
    } catch (error) {
      console.error("Logout failed:", error);
    }
  }

  return (
    <>
      {sidebarOpen && (
        <button
          type="button"
          aria-label="Close navigation"
          className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}
      <aside
        className={`fixed inset-y-0 left-0 z-50 flex w-64 flex-col justify-between overflow-y-auto bg-green-950 text-white shadow-2xl transition-transform duration-300 md:w-72 ${
          sidebarOpen ? "translate-x-0" : "-translate-x-full"
        } lg:translate-x-0`}
      >
        <div>
          <div className="flex items-center justify-between px-6 py-6">
            <BrandMark light />
            <button
              type="button"
              onClick={() => setSidebarOpen(false)}
              className="rounded-lg p-2 text-green-100 hover:bg-white/10 lg:hidden"
              aria-label="Close navigation menu"
            >
              <FaTimes />
            </button>
          </div>

          <p className="px-7 pb-3 text-[11px] font-bold uppercase tracking-[0.2em] text-green-100/50">
            Farm workspace
          </p>
          <nav className="space-y-1 px-3" aria-label="Farm workspace">
            {menuItems.map((item) => (
              <NavLink
                key={item.title}
                to={item.path}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-4 rounded-xl px-4 py-3.5 text-sm font-semibold transition ${
                    isActive
                      ? "bg-white/10 text-lime-200 shadow-inner"
                      : "text-green-100/75 hover:bg-white/5 hover:text-white"
                  }`
                }
              >
                <span className="text-lg">{item.icon}</span>
                {item.title}
              </NavLink>
            ))}
          </nav>
        </div>

        <div className="border-t border-white/10 p-5">
          <button
            type="button"
            onClick={() =>
              sensorConnected
                ? cameraRef.current?.disconnect()
                : cameraRef.current?.connect()
            }
            className={`flex w-full items-center justify-center gap-2 rounded-xl py-3 text-sm font-bold transition ${
              sensorConnected
                ? "bg-red-500 text-white hover:bg-red-600"
                : "bg-lime-200 text-green-950 hover:bg-lime-100"
            }`}
          >
            {sensorConnected ? <FaTimes /> : <FaPlusCircle />}
            {sensorConnected ? "Disconnect camera" : "Connect camera"}
          </button>

          <div className="mt-6 flex items-center gap-3">
            <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-green-800 font-bold text-lime-100">
              {displayName.trim().charAt(0).toUpperCase()}
            </div>
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-semibold text-white">{displayName}</p>
              <p className="text-xs text-green-100/55">Farm account</p>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-lg p-2 text-green-100/70 hover:bg-white/10 hover:text-white"
              aria-label="Log out"
            >
              <FaSignOutAlt />
            </button>
          </div>
        </div>
      </aside>
    </>
  );
}

export default Sidebar;
