import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import client from "../api/client.js";

export default function CampaignCreate() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    name: "",
    totalBudget: "",
    cpm: "",
    cpc: "",
    contentCategory: "",
    locations: "",
    minAge: "",
    maxAge: "",
    languages: "",
    devices: "",
    interests: "",
  });
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  function update(field, value) {
    setForm((f) => ({ ...f, [field]: value }));
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      await client.post("/api/campaigns", {
        name: form.name,
        totalBudget: Number(form.totalBudget),
        cpm: Number(form.cpm),
        cpc: form.cpc ? Number(form.cpc) : 0,
        contentCategory: form.contentCategory,
        targeting: {
          locations: form.locations,
          minAge: form.minAge ? Number(form.minAge) : null,
          maxAge: form.maxAge ? Number(form.maxAge) : null,
          languages: form.languages,
          devices: form.devices,
          interests: form.interests,
        },
      });
      navigate("/");
    } catch (err) {
      setError(JSON.stringify(err.response?.data ?? "Failed to create campaign"));
    } finally {
      setSubmitting(false);
    }
  }

  const inputClass = "border border-gray-300 rounded-md px-3 py-2 text-sm w-full";
  const labelClass = "text-xs font-medium text-gray-600 mb-1 block";

  return (
    <div className="max-w-2xl mx-auto bg-white p-6 rounded-xl border border-gray-200 shadow-sm">
      <h1 className="text-xl font-semibold mb-4">Create Campaign</h1>
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <div>
          <label className={labelClass}>Campaign name</label>
          <input className={inputClass} value={form.name} onChange={(e) => update("name", e.target.value)} required />
        </div>

        <div className="grid grid-cols-3 gap-3">
          <div>
            <label className={labelClass}>Total budget (₹)</label>
            <input type="number" className={inputClass} value={form.totalBudget} onChange={(e) => update("totalBudget", e.target.value)} required />
          </div>
          <div>
            <label className={labelClass}>CPM (₹ / 1000 views)</label>
            <input type="number" className={inputClass} value={form.cpm} onChange={(e) => update("cpm", e.target.value)} required />
          </div>
          <div>
            <label className={labelClass}>CPC (₹ / click)</label>
            <input type="number" className={inputClass} value={form.cpc} onChange={(e) => update("cpc", e.target.value)} />
          </div>
        </div>

        <div>
          <label className={labelClass}>Content category</label>
          <input className={inputClass} placeholder="e.g. sports, cooking, tech" value={form.contentCategory} onChange={(e) => update("contentCategory", e.target.value)} />
        </div>

        <div className="border-t border-gray-100 pt-4">
          <h2 className="text-sm font-semibold text-gray-700 mb-3">Target audience</h2>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className={labelClass}>Locations (comma-separated)</label>
              <input className={inputClass} placeholder="IN,US,UK" value={form.locations} onChange={(e) => update("locations", e.target.value)} />
            </div>
            <div>
              <label className={labelClass}>Devices (comma-separated)</label>
              <input className={inputClass} placeholder="mobile,desktop,tv" value={form.devices} onChange={(e) => update("devices", e.target.value)} />
            </div>
            <div>
              <label className={labelClass}>Min age</label>
              <input type="number" className={inputClass} value={form.minAge} onChange={(e) => update("minAge", e.target.value)} />
            </div>
            <div>
              <label className={labelClass}>Max age</label>
              <input type="number" className={inputClass} value={form.maxAge} onChange={(e) => update("maxAge", e.target.value)} />
            </div>
            <div>
              <label className={labelClass}>Languages (comma-separated)</label>
              <input className={inputClass} placeholder="en,hi,ta" value={form.languages} onChange={(e) => update("languages", e.target.value)} />
            </div>
            <div>
              <label className={labelClass}>Interests / keywords</label>
              <input className={inputClass} placeholder="cricket,fitness,gym" value={form.interests} onChange={(e) => update("interests", e.target.value)} />
            </div>
          </div>
        </div>

        {error && <div className="text-xs text-red-600 break-all">{error}</div>}

        <button type="submit" disabled={submitting} className="bg-brand text-white rounded-md py-2 text-sm hover:bg-brand-dark disabled:opacity-50">
          {submitting ? "Creating..." : "Create Campaign"}
        </button>
      </form>
    </div>
  );
}
