import React, { useState } from "react";
import { useNavigate, Link } from "react-router-dom";
import client from "../api/client.js";

export default function Register() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [companyName, setCompanyName] = useState("");
  const [error, setError] = useState("");
  const navigate = useNavigate();

  async function handleSubmit(e) {
    e.preventDefault();
    setError("");
    try {
      const { data } = await client.post("/api/auth/register", { email, password, companyName });
      localStorage.setItem("ads_jwt_token", data.token);
      navigate("/");
    } catch (err) {
      setError(err.response?.data ?? "Registration failed");
    }
  }

  return (
    <div className="max-w-sm mx-auto mt-16 bg-white p-6 rounded-xl border border-gray-200 shadow-sm">
      <h1 className="text-xl font-semibold mb-4">Create Advertiser Account</h1>
      <form onSubmit={handleSubmit} className="flex flex-col gap-3">
        <input
          type="text"
          placeholder="Company name"
          value={companyName}
          onChange={(e) => setCompanyName(e.target.value)}
          className="border border-gray-300 rounded-md px-3 py-2 text-sm"
        />
        <input
          type="email"
          placeholder="Email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          className="border border-gray-300 rounded-md px-3 py-2 text-sm"
          required
        />
        <input
          type="password"
          placeholder="Password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          className="border border-gray-300 rounded-md px-3 py-2 text-sm"
          required
        />
        {error && <div className="text-xs text-red-600">{String(error)}</div>}
        <button type="submit" className="bg-brand text-white rounded-md py-2 text-sm hover:bg-brand-dark">
          Register
        </button>
      </form>
      <p className="text-xs text-gray-500 mt-3">
        Already have an account? <Link to="/login" className="text-brand">Log in</Link>
      </p>
    </div>
  );
}
