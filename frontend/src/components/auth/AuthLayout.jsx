import AuthLeft from "./AuthLeft";
import BrandMark from "../BrandMark";

function AuthLayout({ children }) {
  return (
    <div className="min-h-screen bg-[#f7f7f1]">

      <div className="mx-auto grid min-h-screen max-w-[1600px] lg:grid-cols-[1.05fr_0.95fr]">

        <AuthLeft />

        <div className="flex items-center justify-center px-6 py-10">
          <div className="w-full max-w-xl">
            <div className="mb-7 lg:hidden">
              <BrandMark />
            </div>
            {children}
          </div>
        </div>

      </div>

    </div>
  );
}

export default AuthLayout;