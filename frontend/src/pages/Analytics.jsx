import React, { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import {
  LineChart, Line, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
} from "recharts";
import client from "../api/client.js";
import StatCard from "../components/StatCard.jsx";

export default function Analytics() {
  const { id } = useParams();
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let interval;
    async function load() {
      try {
        const { data } = await client.get(`/api/analytics/campaign/${id}`);
        setData(data);
      } catch (err) {
        setError("Failed to load analytics");
      }
    }
    load();
    interval = setInterval(load, 5000); // near real-time refresh
    return () => clearInterval(interval);
  }, [id]);

  if (error) return <div className="text-sm text-red-600">{error}</div>;
  if (!data) return <div className="text-sm text-gray-500">Loading analytics...</div>;

  return (
    <div className="flex flex-col gap-6">
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <StatCard label="Impressions" value={data.totalImpressions.toLocaleString()} />
        <StatCard label="CTR" value={`${data.ctr}%`} accent="text-brand" />
        <StatCard label="Revenue Spent" value={`₹${Number(data.revenueSpent).toLocaleString()}`} accent="text-green-600" />
        <StatCard label="Budget Remaining" value={`₹${Number(data.budgetRemaining).toLocaleString()}`} />
      </div>

      <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
        <h2 className="text-sm font-semibold text-gray-700 mb-3">Hourly Views</h2>
        <ResponsiveContainer width="100%" height={260}>
          <LineChart data={data.hourly}>
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis dataKey="hour" tick={{ fontSize: 11 }} />
            <YAxis tick={{ fontSize: 11 }} />
            <Tooltip />
            <Legend />
            <Line type="monotone" dataKey="impressions" stroke="#4f46e5" strokeWidth={2} name="Impressions" />
            <Line type="monotone" dataKey="clicks" stroke="#16a34a" strokeWidth={2} name="Clicks" />
          </LineChart>
        </ResponsiveContainer>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
          <h2 className="text-sm font-semibold text-gray-700 mb-3">Top Devices</h2>
          <ResponsiveContainer width="100%" height={240}>
            <BarChart data={data.topDevices}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="device" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip />
              <Bar dataKey="impressions" fill="#4f46e5" name="Impressions" />
              <Bar dataKey="clicks" fill="#16a34a" name="Clicks" />
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
          <h2 className="text-sm font-semibold text-gray-700 mb-3">Top Countries / Cities</h2>
          <table className="w-full text-sm">
            <thead>
              <tr className="text-left text-xs text-gray-500 border-b border-gray-100">
                <th className="py-1">Country</th>
                <th className="py-1">City</th>
                <th className="py-1 text-right">Impressions</th>
                <th className="py-1 text-right">Clicks</th>
              </tr>
            </thead>
            <tbody>
              {data.topGeo.map((g, idx) => (
                <tr key={idx} className="border-b border-gray-50">
                  <td className="py-1">{g.country}</td>
                  <td className="py-1">{g.city}</td>
                  <td className="py-1 text-right">{g.impressions}</td>
                  <td className="py-1 text-right">{g.clicks}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
