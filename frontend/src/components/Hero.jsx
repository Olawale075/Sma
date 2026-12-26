import { Link } from "react-router-dom";
import { FaArrowRight, FaBroadcastTower, FaTint } from "react-icons/fa";

import farmImage from "../assets/farm.png";

function Hero() {
  return (
    <section className="overflow-hidden bg-[#f3f2e8]">
      <div className="mx-auto grid min-h-[680px] max-w-7xl items-center gap-12 px-6 py-14 sm:px-8 lg:grid-cols-[1fr_1.05fr] lg:gap-16 lg:py-20">
        <div className="relative z-10">
          <div className="mb-7 inline-flex items-center gap-2 rounded-full border border-green-800/15 bg-white/75 px-4 py-2 text-xs font-bold uppercase tracking-[0.16em] text-green-800 shadow-sm">
            <FaBroadcastTower />
            Practical intelligence for the field
          </div>

          <h1 className="max-w-2xl text-5xl font-extrabold leading-[1.04] tracking-tight text-stone-900 sm:text-6xl xl:text-7xl">
            Know your field.
            <span className="mt-2 block text-green-700">Grow with confidence.</span>
          </h1>
          <p className="mt-7 max-w-xl text-lg leading-8 text-stone-600">
            FarmerEye brings crop checks and live farm conditions into one
            simple workspace, so you can spot changes early and act with care.
          </p>

          <div className="mt-9 flex flex-wrap gap-3">
            <Link
              to="/signup"
              className="inline-flex items-center gap-3 rounded-xl bg-green-800 px-6 py-4 font-bold text-white shadow-lg shadow-green-950/15 transition hover:-translate-y-0.5 hover:bg-green-950"
            >
              Set up your farm <FaArrowRight />
            </Link>
            <a
              href="#how-it-works"
              className="rounded-xl border border-stone-300 bg-white/70 px-6 py-4 font-bold text-stone-700 transition hover:border-green-700 hover:text-green-800"
            >
              Explore the platform
            </a>
          </div>

          <div className="mt-10 flex flex-wrap gap-x-7 gap-y-3 text-sm font-semibold text-stone-600">
            <span className="inline-flex items-center gap-2"><FaTint className="text-green-700" /> Soil and climate signals</span>
            <span className="inline-flex items-center gap-2"><FaBroadcastTower className="text-green-700" /> Connected field sensors</span>
          </div>
        </div>

        <div className="relative mx-auto w-full max-w-2xl lg:max-w-none">
          <div className="absolute -inset-4 rotate-2 rounded-[2rem] bg-[#d9dfc0]" />
          <div className="relative overflow-hidden rounded-[1.75rem] shadow-2xl shadow-green-950/20">
            <img
              src={farmImage}
              alt="Aerial view of crops growing across a farm"
              className="h-[390px] w-full object-cover sm:h-[500px]"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-green-950/70 via-transparent to-transparent" />
            <div className="absolute bottom-5 left-5 right-5 flex flex-wrap items-end justify-between gap-4 text-white sm:bottom-7 sm:left-7 sm:right-7">
              <div>
                <p className="text-xs font-bold uppercase tracking-[0.2em] text-lime-200">Field note</p>
                <p className="mt-1 text-xl font-bold">One view, better decisions</p>
              </div>
              <div className="rounded-xl border border-white/20 bg-white/15 px-4 py-3 text-sm backdrop-blur-md">
                <span className="block text-white/70">Built around your farm</span>
                <span className="font-bold">Crop / Soil / Climate</span>
              </div>
            </div>
          </div>
          <div className="absolute -left-5 top-8 hidden rounded-2xl border border-white/70 bg-white/95 p-4 shadow-xl sm:block">
            <p className="text-xs font-bold uppercase tracking-widest text-stone-500">Field signals</p>
            <p className="mt-1 font-bold text-green-800">Connected and ready</p>
          </div>
        </div>
      </div>
    </section>
  );
}

export default Hero;
