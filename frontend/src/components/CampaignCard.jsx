import React from "react";
import { Link } from "react-router-dom";

const statusStyles = {
  ACTIVE: "bg-green-100 text-green-700",
  PAUSED: "bg-yellow-100 text-yellow-700",
  STOPPED: "bg-gray-100 text-gray-600",
  DRAFT: "bg-blue-100 text-blue-700",
  BUDGET_EXHAUSTED: "bg-red-100 text-red-700",
};

export default function CampaignCard({ campaign, onStart, onStop, onUpload }) {
  const badge = statusStyles[campaign.status] || "bg-gray-100 text-gray-600";

  return (
    <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm flex flex-col gap-3">
      <div className="flex items-start justify-between">
        <div>
          <div className="font-semibold text-gray-900">{campaign.name}</div>
          <div className="text-xs text-gray-500">{campaign.contentCategory || "uncategorized"}</div>
        </div>
        <span className={`text-xs px-2 py-1 rounded-full ${badge}`}>{campaign.status}</span>
      </div>

      <div className="grid grid-cols-2 gap-2 text-sm text-gray-600">
        <div>Budget: ₹{Number(campaign.totalBudget).toLocaleString()}</div>
        <div>Remaining: ₹{Number(campaign.remainingBudget).toLocaleString()}</div>
        <div>CPM: ₹{Number(campaign.cpm).toLocaleString()}</div>
        <div>CPC: ₹{Number(campaign.cpc || 0).toLocaleString()}</div>
      </div>

      <div className="flex items-center gap-2 pt-2 border-t border-gray-100">
        <Link
          to={`/campaigns/${campaign.id}/analytics`}
          className="text-xs bg-brand/10 text-brand px-3 py-1.5 rounded-md hover:bg-brand/20"
        >
          Analytics
        </Link>
        <label className="text-xs bg-gray-100 text-gray-700 px-3 py-1.5 rounded-md hover:bg-gray-200 cursor-pointer">
          Upload media
          <input
            type="file"
            accept="image/*,video/*"
            className="hidden"
            onChange={(e) => e.target.files[0] && onUpload(campaign.id, e.target.files[0])}
          />
        </label>
        {campaign.status === "ACTIVE" ? (
          <button
            onClick={() => onStop(campaign.id)}
            className="text-xs bg-red-50 text-red-600 px-3 py-1.5 rounded-md hover:bg-red-100 ml-auto"
          >
            Stop
          </button>
        ) : (
          <button
            onClick={() => onStart(campaign.id)}
            className="text-xs bg-green-50 text-green-600 px-3 py-1.5 rounded-md hover:bg-green-100 ml-auto"
          >
            Start
          </button>
        )}
      </div>
    </div>
  );
}
