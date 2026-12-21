import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Search,
  Eye,
  Trash2,
  ChevronLeft,
  ChevronRight,
  SearchCheck,
  AlertCircle,
} from "lucide-react";
import api, { getApiErrorMessage } from "../api/api";
import AppLayout from "../components/AppLayout";
import VerdictBadge from "../components/VerdictBadge";
import LoadingSpinner from "../components/LoadingSpinner";
import ConfirmModal from "../components/ConfirmModal";
import Toast from "../components/Toast";

export default function HistoryPage() {
  const [search, setSearch] = useState("");
  const [verdict, setVerdict] = useState("ALL");
  const [sort, setSort] = useState("desc");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [toast, setToast] = useState({ message: "", type: "success" });

  const fetchHistory = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = { page, size: 10, sort };
      if (search.trim()) params.search = search.trim();
      if (verdict !== "ALL") params.verdict = verdict;
      const res = await api.get("/verification/history", { params });
      setData(res.data);
    } catch (err) {
      setError(getApiErrorMessage(err, "Failed to load verification history."));
    } finally {
      setLoading(false);
    }
  }, [page, sort, search, verdict]);

  useEffect(() => {
    const debounce = setTimeout(fetchHistory, 250);
    return () => clearTimeout(debounce);
  }, [fetchHistory]);

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await api.delete(`/verification/${deleteTarget.id}`);
      setToast({ message: "Verification report deleted.", type: "success" });
      setDeleteTarget(null);
      fetchHistory();
    } catch (err) {
      setToast({
        message: getApiErrorMessage(err, "Failed to delete report."),
        type: "error",
      });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <AppLayout>
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-6">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold text-[#1F1D2E]">
            Verification History
          </h1>
          <p className="mt-1 text-sm text-[#7B7496]">
            Search, filter, and revisit your saved verification reports.
          </p>
        </div>
        <Link
          to="/verify"
          className="tl-btn-primary inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm"
        >
          <SearchCheck className="w-4 h-4" />
          New Verification
        </Link>
      </div>

      {/* Filters Toolbar */}
      <div className="tl-panel p-4 mb-6 grid sm:grid-cols-3 gap-3">
        <div className="relative sm:col-span-1">
          <Search className="w-4 h-4 text-[#7B7496] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
            placeholder="Search by article title..."
            className="tl-input w-full pl-9 pr-3 py-2"
          />
        </div>

        <select
          value={verdict}
          onChange={(e) => {
            setVerdict(e.target.value);
            setPage(0);
          }}
          className="tl-input px-3 py-2"
        >
          <option value="ALL">All Verdicts</option>
          <option value="VERIFIED">Verified</option>
          <option value="MOSTLY_TRUE">Mostly True</option>
          <option value="MISLEADING">Misleading</option>
          <option value="FALSE">False</option>
          <option value="UNVERIFIED">Unverified</option>
        </select>

        <select
          value={sort}
          onChange={(e) => {
            setSort(e.target.value);
            setPage(0);
          }}
          className="tl-input px-3 py-2"
        >
          <option value="desc">Newest First</option>
          <option value="asc">Oldest First</option>
        </select>
      </div>

      {error && (
        <div className="mb-4 p-4 rounded-xl bg-[#F1ECF9] border border-[#D48A95] text-[#7B3340] text-sm flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0 text-[#D48A95]" />
          {error}
        </div>
      )}

      {/* Results Table */}
      <div className="tl-panel overflow-hidden">
        {loading ? (
          <LoadingSpinner label="Fetching history..." />
        ) : !data || data.content.length === 0 ? (
          <div className="py-16 text-center bg-[#F1ECF9]/60">
            <SearchCheck className="w-10 h-10 text-[#9B8AD4] mx-auto mb-3" />
            <p className="text-sm font-bold text-[#1F1D2E]">
              No matching verification reports found
            </p>
            <p className="text-xs text-[#7B7496] mt-1">
              Try clearing your filters or run a new content verification.
            </p>
          </div>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-[#F1ECF9] text-xs uppercase text-[#7B7496] border-b border-[#D5C7EE]">
                  <tr>
                    <th className="px-5 py-3">Article</th>
                    <th className="px-5 py-3">Verdict</th>
                    <th className="px-5 py-3">Score</th>
                    <th className="px-5 py-3">Date</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#D5C7EE]">
                  {data.content.map((item) => (
                    <tr
                      key={item.id}
                      className="hover:bg-[#F1ECF9] transition-colors duration-150"
                    >
                      <td className="px-5 py-4 max-w-md">
                        <Link
                          to={`/results/${item.id}`}
                          className="font-semibold text-[#1F1D2E] hover:text-[#6B82B8] line-clamp-1 transition"
                        >
                          {item.articleTitle}
                        </Link>
                        <p className="text-xs text-[#7B7496] mt-0.5 truncate">
                          {item.publisher || "Unknown Publisher"}
                        </p>
                      </td>
                      <td className="px-5 py-4 whitespace-nowrap">
                        <VerdictBadge verdict={item.verdict} />
                      </td>
                      <td className="px-5 py-4 font-bold text-[#6B82B8] whitespace-nowrap">
                        {item.credibilityScore}/100
                      </td>
                      <td className="px-5 py-4 text-xs text-[#7B7496] whitespace-nowrap">
                        {item.createdAt
                          ? new Date(item.createdAt).toLocaleString()
                          : ""}
                      </td>
                      <td className="px-5 py-4 text-right whitespace-nowrap">
                        <div className="inline-flex items-center gap-2">
                          <Link
                            to={`/results/${item.id}`}
                            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-[#F1ECF9] text-[#1F1D2E] hover:bg-[#6B82B8] hover:text-[#F8F7FC] border border-[#D5C7EE] text-xs font-semibold active:scale-[0.98] transition-all duration-200"
                          >
                            <Eye className="w-3.5 h-3.5" />
                            View
                          </Link>
                          <button
                            onClick={() => setDeleteTarget(item)}
                            className="p-1.5 rounded-lg text-[#7B7496] hover:text-[#7B3340] hover:bg-[#D48A95]/20 transition-all duration-200"
                            aria-label="Delete report"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {/* Pagination Footer */}
            <div className="px-5 py-3.5 border-t border-[#D5C7EE] bg-[#F1ECF9] flex items-center justify-between text-xs text-[#7B7496]">
              <span>
                Showing page <strong className="text-[#1F1D2E]">{data.page + 1}</strong> of{" "}
                <strong className="text-[#1F1D2E]">{Math.max(1, data.totalPages)}</strong> (
                {data.totalElements} total)
              </span>
              <div className="flex items-center gap-2">
                <button
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  disabled={data.page === 0}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-[#D5C7EE] bg-[#E3D9F4] text-[#1F1D2E] font-semibold hover:border-[#9B8AD4] hover:bg-[#F8F7FC] active:scale-[0.98] disabled:opacity-40 transition-all duration-200"
                >
                  <ChevronLeft className="w-3.5 h-3.5" />
                  Prev
                </button>
                <button
                  onClick={() => setPage((p) => p + 1)}
                  disabled={data.last || data.totalPages <= 1}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-[#D5C7EE] bg-[#E3D9F4] text-[#1F1D2E] font-semibold hover:border-[#9B8AD4] hover:bg-[#F8F7FC] active:scale-[0.98] disabled:opacity-40 transition-all duration-200"
                >
                  Next
                  <ChevronRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          </>
        )}
      </div>

      <ConfirmModal
        open={Boolean(deleteTarget)}
        title="Delete verification report?"
        description={`"${deleteTarget?.articleTitle || ""}" will be permanently removed from your history.`}
        loading={deleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />

      <Toast
        message={toast.message}
        type={toast.type}
        onClose={() => setToast({ message: "", type: "success" })}
      />
    </AppLayout>
  );
}
