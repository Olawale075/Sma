import { FaSeedling } from "react-icons/fa";

function BrandMark({ light = false, compact = false }) {
  return (
    <span className="inline-flex items-center gap-3">
      <span
        className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl ${
          light ? "bg-white/10 text-lime-200" : "bg-green-700 text-lime-100"
        }`}
        aria-hidden="true"
      >
        <FaSeedling className="text-lg" />
      </span>
      {!compact && (
        <span
          className={`text-2xl font-extrabold tracking-tight ${
            light ? "text-white" : "text-stone-900"
          }`}
        >
          Farmer<span className={light ? "text-lime-200" : "text-amber-700"}>Eye</span>
        </span>
      )}
    </span>
  );
}

export default BrandMark;
