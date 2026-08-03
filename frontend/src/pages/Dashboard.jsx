import React, { useEffect, useState } from "react";
import client from "../api/client.js";
import CampaignCard from "../components/CampaignCard.jsx";
import StatCard from "../components/StatCard.jsx";

export default function Dashboard() {
  const [campaigns, setCampaigns] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  async function load() {
    setLoading(true);
    try {
      const { data } = await client.get("/api/campaigns");
      setCampaigns(data);
    } catch (err) {
      setError("Failed to load campaigns");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function handleStart(id) {
    await client.post(`/api/campaigns/${id}/start`);
    load();
  }

  async function handleStop(id) {
    await client.post(`/api/campaigns/${id}/stop`);
    load();
  }

  async function handleUpload(id, file) {
    const formData = new FormData();
    formData.append("file", file);
    await client.post(`/api/campaigns/${id}/media`, formData, {
      headers: { "Content-Type": "multipart/form-data" },
    });
    load();
  }

  const active = campaigns.filter((c) => c.status === "ACTIVE").length;
  const totalBudget = campaigns.reduce((sum, c) => sum + Number(c.totalBudget || 0), 0);
  const totalRemaining = campaigns.reduce((sum, c) => sum + Number(c.remainingBudget || 0), 0);

  return (
    <div className="flex flex-col gap-6">
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <StatCard label="Campaigns" value={campaigns.length} />
        <StatCard label="Active" value={active} accent="text-green-600" />
        <StatCard label="Total Budget" value={`₹${totalBudget.toLocaleString()}`} />
        <StatCard label="Remaining Budget" value={`₹${totalRemaining.toLocaleString()}`} />
      </div>

      {loading && <div className="text-sm text-gray-500">Loading campaigns...</div>}
      {error && <div className="text-sm text-red-600">{error}</div>}

      {!loading && campaigns.length === 0 && (
        <div className="text-sm text-gray-500 bg-white border border-gray-200 rounded-xl p-6 text-center">
          No campaigns yet. Create your first campaign to start serving ads.
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {campaigns.map((c) => (
          <CampaignCard
            key={c.id}
            campaign={c}
            onStart={handleStart}
            onStop={handleStop}
            onUpload={handleUpload}
          />
        ))}
      </div>
    </div>
  );
}
