import farmImage from "../../assets/farm.png";
import BrandMark from "../BrandMark";

function AuthLeft() {
  return (
    <section
      className="relative hidden overflow-hidden bg-cover bg-center lg:flex"
      style={{ backgroundImage: `url(${farmImage})` }}
      aria-label="FarmerEye field monitoring"
    >
      <div className="absolute inset-0 bg-gradient-to-t from-green-950/90 via-green-950/20 to-green-950/20" />
      <div className="relative z-10 flex w-full flex-col justify-between p-10 xl:p-14">
        <BrandMark light />
        <div className="max-w-xl text-white">
          <p className="mb-4 text-xs font-bold uppercase tracking-[0.25em] text-lime-200">
            A clearer view of every field
          </p>
          <h1 className="text-5xl font-extrabold leading-tight xl:text-6xl">
            Grow with the signals your farm gives you.
          </h1>
          <p className="mt-5 max-w-lg text-lg leading-8 text-white/80">
            Bring crop observations and live sensor readings together, so the
            next decision feels a little more certain.
          </p>
          <div className="mt-8 inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-4 py-2 text-sm font-semibold backdrop-blur">
            <span className="h-2 w-2 rounded-full bg-lime-300" />
            Field data, made useful
          </div>
        </div>
      </div>
    </section>
  );
}

export default AuthLeft;
