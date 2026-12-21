import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  FileCheck2,
  CheckCircle2,
  ShieldCheck,
  AlertTriangle,
  XCircle,
  HelpCircle,
  ArrowRight,
  SearchCheck,
  AlertCircle,
} from "lucide-react";
import api, { getApiErrorMessage } from "../api/api";
import { useAuth } from "../context/AuthContext";
import AppLayout from "../components/AppLayout";
import VerdictBadge from "../components/VerdictBadge";
import LoadingSpinner from "../components/LoadingSpinner";

export default function DashboardPage() {
  const { user } = useAuth();
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    const fetchStats = async () => {
      try {
        const { data } = await api.get("/dashboard/stats");
        if (active) setStats(data);
      } catch (err) {
        if (active) setError(getApiErrorMessage(err, "Failed to load dashboard data."));
      } finally {
        if (active) setLoading(false);
      }
    };
    fetchStats();
    return () => {
      active = false;
    };
  }, []);

  const cards = stats
    ? [
        { label: "Total Analyzed", value: stats.totalAnalyzed, Icon: FileCheck2, color: "text-[#6B82B8] bg-[#F1ECF9] border-[#D5C7EE]" },
        { label: "Verified", value: stats.verifiedCount, Icon: CheckCircle2, color: "text-[#8EB9A8] bg-[#F1ECF9] border-[#D5C7EE]" },
        { label: "Mostly True", value: stats.mostlyTrueCount, Icon: ShieldCheck, color: "text-[#6B82B8] bg-[#F1ECF9] border-[#D5C7EE]" },
        { label: "Misleading", value: stats.misleadingCount, Icon: AlertTriangle, color: "text-[#D4A57E] bg-[#F1ECF9] border-[#D5C7EE]" },
        { label: "False", value: stats.falseCount, Icon: XCircle, color: "text-[#D48A95] bg-[#F1ECF9] border-[#D5C7EE]" },
        { label: "Unverified", value: stats.unverifiedCount, Icon: HelpCircle, color: "text-[#9B8AD4] bg-[#F1ECF9] border-[#D5C7EE]" },
      ]
    : [];

  const barData = stats
    ? [
        { label: "Verified", count: stats.verifiedCount, bar: "bg-[#8EB9A8]" },
        { label: "Mostly True", count: stats.mostlyTrueCount, bar: "bg-[#6B82B8]" },
        { label: "Misleading", count: stats.misleadingCount, bar: "bg-[#D4A57E]" },
        { label: "False", count: stats.falseCount, bar: "bg-[#D48A95]" },
        { label: "Unverified", count: stats.unverifiedCount, bar: "bg-[#9B8AD4]" },
      ]
    : [];

  return (
    <AppLayout>
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-8">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold text-[#1F1D2E]">
            Welcome back, {user?.name?.split(" ")[0] || "Analyst"}
          </h1>
          <p className="mt-1 text-sm text-[#7B7496]">
            Overview of your personal verification activity and verdict distribution.
          </p>
        </div>
        <Link
          to="/verify"
          className="tl-btn-primary inline-flex items-center justify-center gap-2 px-5 py-2.5 text-sm"
        >
          <SearchCheck className="w-4 h-4" />
          New Verification
        </Link>
      </div>

      {loading && <LoadingSpinner label="Loading your dashboard..." />}

      {error && (
        <div className="flex items-start gap-2.5 p-4 rounded-xl bg-[#F1ECF9] border border-[#D48A95] text-[#7B3340] text-sm mb-6">
          <AlertCircle className="w-5 h-5 shrink-0 text-[#D48A95]" />
          <span>{error}</span>
        </div>
      )}

      {!loading && stats && (
        <>
          {/* Stat Cards */}
          <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4 mb-8">
            {cards.map(({ label, value, Icon, color }) => (
              <div key={label} className="tl-card p-4">
                <div className={`w-9 h-9 rounded-xl border flex items-center justify-center mb-3 ${color}`}>
                  <Icon className="w-5 h-5" />
                </div>
                <p className="text-2xl font-extrabold text-[#1F1D2E]">{value}</p>
                <p className="text-xs font-semibold text-[#7B7496] mt-0.5">{label}</p>
              </div>
            ))}
          </div>

          <div className="grid lg:grid-cols-3 gap-6">
            {/* Distribution Chart */}
            <div className="tl-card p-6">
              <h2 className="text-base font-bold text-[#1F1D2E] mb-1">
                Verdict Distribution
              </h2>
              <p className="text-xs text-[#7B7496] mb-5">
                Based on your {stats.totalAnalyzed} saved verification(s)
              </p>

              <div className="space-y-4">
                {barData.map(({ label, count, bar }) => {
                  const pct =
                    stats.totalAnalyzed > 0
                      ? Math.round((count / stats.totalAnalyzed) * 100)
                      : 0;
                  return (
                    <div key={label}>
                      <div className="flex justify-between text-xs font-semibold mb-1">
                        <span className="text-[#1F1D2E]">{label}</span>
                        <span className="text-[#7B7496]">
                          {count} ({pct}%)
                        </span>
                      </div>
                      <div className="h-2.5 bg-[#F1ECF9] border border-[#D5C7EE] rounded-full overflow-hidden">
                        <div
                          className={`h-full rounded-full transition-all duration-500 ${bar}`}
                          style={{ width: `${pct}%` }}
                        />
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* Recent Activity */}
            <div className="lg:col-span-2 tl-card p-6">
              <div className="flex items-center justify-between mb-5">
                <div>
                  <h2 className="text-base font-bold text-[#1F1D2E]">
                    Recent Activity
                  </h2>
                  <p className="text-xs text-[#7B7496]">
                    Your 5 most recent verification reports
                  </p>
                </div>
                <Link
                  to="/history"
                  className="text-xs font-semibold text-[#6B82B8] hover:text-[#1F1D2E] hover:underline inline-flex items-center gap-1 transition"
                >
                  View all <ArrowRight className="w-3.5 h-3.5" />
                </Link>
              </div>

              {stats.recentActivity.length === 0 ? (
                <div className="text-center py-12 border-2 border-dashed border-[#D5C7EE] bg-[#F1ECF9] rounded-xl">
                  <SearchCheck className="w-8 h-8 text-[#9B8AD4] mx-auto mb-2" />
                  <p className="text-sm font-bold text-[#1F1D2E]">
                    No verifications yet
                  </p>
                  <p className="text-xs text-[#7B7496] mt-1 mb-4">
                    Submit your first news article URL or text to generate a report.
                  </p>
                  <Link
                    to="/verify"
                    className="tl-btn-primary inline-flex items-center gap-2 px-4 py-2 text-xs"
                  >
                    Start First Verification
                  </Link>
                </div>
              ) : (
                <div className="divide-y divide-[#D5C7EE]">
                  {stats.recentActivity.map((item) => (
                    <Link
                      key={item.id}
                      to={`/results/${item.id}`}
                      className="py-3.5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 hover:bg-[#F1ECF9] -mx-2 px-3 rounded-xl transition-all duration-200 hover:translate-x-0.5"
                    >
                      <div className="min-w-0">
                        <p className="text-sm font-semibold text-[#1F1D2E] truncate">
                          {item.articleTitle}
                        </p>
                        <p className="text-xs text-[#7B7496] mt-0.5">
                          {item.publisher || "Unknown"} •{" "}
                          {item.createdAt
                            ? new Date(item.createdAt).toLocaleString()
                            : ""}
                        </p>
                      </div>
                      <div className="flex items-center gap-3 shrink-0">
                        <span className="text-xs font-bold text-[#6B82B8]">
                          {item.credibilityScore}/100
                        </span>
                        <VerdictBadge verdict={item.verdict} />
                      </div>
                    </Link>
                  ))}
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </AppLayout>
  );
}
