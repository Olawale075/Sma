import { useState } from "react";
import { Link, NavLink } from "react-router-dom";
import { FaBars, FaTimes } from "react-icons/fa";

import BrandMark from "../BrandMark";

const navLinks = [
  { name: "Home", path: "/" },
  { name: "Features", path: "/#features" },
  { name: "Dashboard", path: "/dashboard" },
  { name: "How it works", path: "/#how-it-works" },
  { name: "About", path: "/about" },
];

function Header() {
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <header className="sticky top-0 z-50 border-b border-stone-200/80 bg-[#f7f7f1]/95 backdrop-blur-xl">
      <div className="mx-auto flex h-[76px] max-w-7xl items-center justify-between px-5 sm:px-8">
        <Link to="/" onClick={() => setMenuOpen(false)} aria-label="FarmerEye home">
          <BrandMark />
        </Link>

        <nav className="hidden items-center gap-1 lg:flex" aria-label="Main navigation">
          {navLinks.map((item) =>
            item.path.includes("#") ? (
              <a
                key={item.name}
                href={item.path}
                className="rounded-full px-4 py-2 text-sm font-semibold text-stone-600 transition hover:bg-green-50 hover:text-green-800"
              >
                {item.name}
              </a>
            ) : (
              <NavLink
                key={item.name}
                to={item.path}
                className={({ isActive }) =>
                  `rounded-full px-4 py-2 text-sm font-semibold transition ${
                    isActive
                      ? "bg-green-100 text-green-800"
                      : "text-stone-600 hover:bg-green-50 hover:text-green-800"
                  }`
                }
              >
                {item.name}
              </NavLink>
            )
          )}
        </nav>

        <div className="hidden items-center gap-5 lg:flex">
          <Link to="/login" className="text-sm font-semibold text-green-800 hover:text-green-950">
            Sign in
          </Link>
          <Link
            to="/signup"
            className="rounded-full bg-green-800 px-5 py-3 text-sm font-bold text-white shadow-sm transition hover:bg-green-950"
          >
            Start monitoring
          </Link>
        </div>

        <button
          type="button"
          onClick={() => setMenuOpen((open) => !open)}
          className="rounded-xl p-3 text-xl text-green-800 hover:bg-green-100 lg:hidden"
          aria-label={menuOpen ? "Close navigation menu" : "Open navigation menu"}
          aria-expanded={menuOpen}
        >
          {menuOpen ? <FaTimes /> : <FaBars />}
        </button>
      </div>

      {menuOpen && (
        <div className="border-t border-stone-200 bg-[#f7f7f1] px-5 py-4 shadow-lg lg:hidden">
          <nav className="mx-auto flex max-w-7xl flex-col" aria-label="Mobile navigation">
            {navLinks.map((item) =>
              item.path.includes("#") ? (
                <a
                  key={item.name}
                  href={item.path}
                  onClick={() => setMenuOpen(false)}
                  className="border-b border-stone-200 py-3 font-semibold text-stone-700"
                >
                  {item.name}
                </a>
              ) : (
                <NavLink
                  key={item.name}
                  to={item.path}
                  onClick={() => setMenuOpen(false)}
                  className={({ isActive }) =>
                    `border-b border-stone-200 py-3 font-semibold ${
                      isActive ? "text-green-800" : "text-stone-700"
                    }`
                  }
                >
                  {item.name}
                </NavLink>
              )
            )}
            <div className="flex gap-3 pt-4">
              <Link
                to="/login"
                onClick={() => setMenuOpen(false)}
                className="flex-1 rounded-xl border border-green-800 px-4 py-3 text-center font-semibold text-green-800"
              >
                Sign in
              </Link>
              <Link
                to="/signup"
                onClick={() => setMenuOpen(false)}
                className="flex-1 rounded-xl bg-green-800 px-4 py-3 text-center font-semibold text-white"
              >
                Get started
              </Link>
            </div>
          </nav>
        </div>
      )}
    </header>
  );
}

export default Header;
