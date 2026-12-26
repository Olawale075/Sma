import { FaBars, FaBell, FaCalendarAlt } from "react-icons/fa";

function Topbar({ setSidebarOpen }) {
  // Format today's date
  const today = new Date().toLocaleDateString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
  });

  return (
    <header className="mb-8 flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
      <div className="flex items-center gap-4">
        <button
          type="button"
          aria-label="Open navigation menu"
          className="rounded-xl bg-white p-3 text-xl text-green-800 shadow-sm lg:hidden"
          onClick={() => setSidebarOpen(true)}
        >
          <FaBars />
        </button>
        <div>
          <p className="text-xs font-bold uppercase tracking-[0.18em] text-green-700">
            FarmerEye workspace
          </p>
          <h1 className="mt-1 text-3xl font-extrabold tracking-tight text-stone-900 sm:text-4xl">
            Farm overview
          </h1>
          <p className="mt-1 text-sm text-stone-500">
            Conditions and observations for your farm
          </p>
        </div>
      </div>
      <div className="flex items-center gap-3 self-start sm:self-auto">
        <div className="flex items-center gap-3 rounded-xl border border-stone-200 bg-white px-4 py-3 shadow-sm">
          <FaCalendarAlt className="text-green-700" />
          <span className="text-sm font-medium text-stone-600">{today}</span>
        </div>
        <button
          type="button"
          aria-label="Notifications"
          className="relative rounded-xl border border-stone-200 bg-white p-3 text-green-800 shadow-sm transition hover:bg-green-50"
        >
          <FaBell className="text-lg" />
          <span className="absolute right-2 top-2 h-2 w-2 rounded-full bg-amber-500" />
        </button>
      </div>
    </header>
  );
}

export default Topbar;