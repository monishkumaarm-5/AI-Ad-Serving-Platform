import React, { useState } from "react";
import { useNavigate, Link } from "react-router-dom";
import client from "../api/client.js";

export default function Login() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const navigate = useNavigate();

  async function handleSubmit(e) {
    e.preventDefault();
    setError("");
    try {
      const { data } = await client.post("/api/auth/login", { email, password });
      localStorage.setItem("ads_jwt_token", data.token);
      navigate("/");
    } catch (err) {
      setError(err.response?.data ?? "Login failed");
    }
  }

  return (
    <div className="max-w-sm mx-auto mt-16 bg-white p-6 rounded-xl border border-gray-200 shadow-sm">
      <h1 className="text-xl font-semibold mb-4">Advertiser Login</h1>
      <form onSubmit={handleSubmit} className="flex flex-col gap-3">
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
          Log in
        </button>
      </form>
      <p className="text-xs text-gray-500 mt-3">
        No account? <Link to="/register" className="text-brand">Register</Link>
      </p>
    </div>
  );
}
