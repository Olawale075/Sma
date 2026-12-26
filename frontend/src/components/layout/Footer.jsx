import { Link } from "react-router-dom";
import { FaFacebook, FaLinkedin, FaTwitter } from "react-icons/fa";

import BrandMark from "../BrandMark";

function Footer() {
  return (
    <footer className="bg-green-950 py-12 text-white">
      <div className="mx-auto flex max-w-7xl flex-col gap-10 px-6 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <Link to="/" aria-label="FarmerEye home">
            <BrandMark light />
          </Link>
          <p className="mt-4 max-w-md text-sm leading-6 text-green-100/75">
            Clearer field signals for healthier crops and more confident growing.
          </p>
        </div>

        <nav className="flex flex-wrap gap-x-7 gap-y-3 text-sm text-green-100/80" aria-label="Footer">
          <Link to="/about" className="hover:text-white">About FarmerEye</Link>
          <Link to="/contact" className="hover:text-white">Contact</Link>
          <Link to="/login" className="hover:text-white">Sign in</Link>
          <Link to="/signup" className="hover:text-white">Create account</Link>
        </nav>

        <div className="flex gap-4 text-xl text-lime-200">
          <a href="#" aria-label="FarmerEye on Facebook"><FaFacebook /></a>
          <a href="#" aria-label="FarmerEye on Twitter"><FaTwitter /></a>
          <a href="#" aria-label="FarmerEye on LinkedIn"><FaLinkedin /></a>
        </div>
      </div>
      <p className="mx-auto mt-10 max-w-7xl border-t border-white/10 px-6 pt-5 text-xs text-green-100/50">
        © {new Date().getFullYear()} FarmerEye. Built for the people who grow our food.
      </p>
    </footer>
  );
}

export default Footer;
