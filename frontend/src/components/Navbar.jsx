import React from "react";
import { Link, useNavigate } from "react-router-dom";

export default function Navbar() {
  const navigate = useNavigate();
  const isAuthed = Boolean(localStorage.getItem("ads_jwt_token"));

  function logout() {
    localStorage.removeItem("ads_jwt_token");
    navigate("/login");
  }

  return (
    <nav className="bg-white border-b border-gray-200">
      <div className="max-w-6xl mx-auto px-4 py-3 flex items-center justify-between">
        <Link to="/" className="text-lg font-semibold text-brand">
          Ad Serving Platform
        </Link>
        <div className="flex items-center gap-4 text-sm">
          {isAuthed ? (
            <>
              <Link to="/" className="text-gray-600 hover:text-brand">
                Dashboard
              </Link>
              <Link to="/campaigns/new" className="text-gray-600 hover:text-brand">
                New Campaign
              </Link>
              <button
                onClick={logout}
                className="bg-gray-100 hover:bg-gray-200 text-gray-700 px-3 py-1.5 rounded-md"
              >
                Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="text-gray-600 hover:text-brand">
                Login
              </Link>
              <Link to="/register" className="text-gray-600 hover:text-brand">
                Register
              </Link>
            </>
          )}
        </div>
      </div>
    </nav>
  );
}
