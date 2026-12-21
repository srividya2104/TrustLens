import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import {
  ArrowLeft,
  FileDown,
  ExternalLink,
  AlertTriangle,
  CheckCircle2,
  XCircle,
  Scale,
  Trash2,
  Info,
  Globe,
  Calendar,
  RefreshCw,
} from "lucide-react";
import api, { getApiErrorMessage } from "../api/api";
import AppLayout from "../components/AppLayout";
import VerdictBadge from "../components/VerdictBadge";
import ScoreGauge from "../components/ScoreGauge";
import LoadingSpinner from "../components/LoadingSpinner";
import ConfirmModal from "../components/ConfirmModal";
import Toast from "../components/Toast";

const ASSESSMENT_STYLES = {
  SUPPORTED: "bg-[#8EB9A8]/25 text-[#2B5344] border-[#8EB9A8]",
  CONTRADICTED: "bg-[#D48A95]/25 text-[#7B3340] border-[#D48A95]",
  MIXED: "bg-[#D4A57E]/25 text-[#6D4728] border-[#D4A57E]",
  OPINION: "bg-[#9B8AD4]/20 text-[#453573] border-[#9B8AD4]",
  INSUFFICIENT_EVIDENCE: "bg-[#E3D9F4] text-[#7B7496] border-[#D5C7EE]",
};

const EVIDENCE_TYPE_LABELS = {
  SUPPORTING: { label: "Supporting", classes: "bg-[#8EB9A8]/25 text-[#2B5344] border-[#8EB9A8]" },
  CONTRADICTING: { label: "Contradicting", classes: "bg-[#D48A95]/25 text-[#7B3340] border-[#D48A95]" },
  FACT_CHECK: { label: "Fact-Check", classes: "bg-[#6B82B8]/20 text-[#304574] border-[#6B82B8]" },
  NEUTRAL: { label: "Context / Neutral", classes: "bg-[#9B8AD4]/20 text-[#453573] border-[#9B8AD4]" },
};

export default function ResultsPage() {
  const { id } = useParams();
  const navigate = useNavigate();

  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [downloading, setDownloading] = useState(false);
  const [reverifying, setReverifying] = useState(false);
  const [showDeleteModal, setShowDeleteModal] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [toast, setToast] = useState({ message: "", type: "success" });

  useEffect(() => {
    let active = true;
    const loadReport = async () => {
      setLoading(true);
      setError("");
      try {
        const { data } = await api.get(`/verification/${id}`);
        if (active) setReport(data);
      } catch (err) {
        if (active) setError(getApiErrorMessage(err, "Could not load verification report."));
      } finally {
        if (active) setLoading(false);
      }
    };
    loadReport();
    return () => {
      active = false;
    };
  }, [id]);

  const handleDownloadPdf = async () => {
    setDownloading(true);
    try {
      const response = await api.get(`/verification/${id}/report`, {
        responseType: "blob",
      });
      const blob = new Blob([response.data], { type: "application/pdf" });
      const blobUrl = window.URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = blobUrl;
      link.download = `trustlens-report-${id}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(blobUrl);
      setToast({ message: "PDF report downloaded.", type: "success" });
    } catch (err) {
      setToast({
        message: getApiErrorMessage(err, "Failed to download PDF report."),
        type: "error",
      });
    } finally {
      setDownloading(false);
    }
  };

  const handleReverify = async () => {
    if (!report) return;

    const hasUrl = Boolean(report.submittedUrl && report.submittedUrl.trim());
    const hasText = Boolean(report.submittedText && report.submittedText.trim());

    if (!hasUrl && !hasText) {
      setToast({
        message: "This record has no saved URL or text to re-verify.",
        type: "error",
      });
      return;
    }

    const payload = hasUrl
      ? {
          title: report.articleTitle || undefined,
          url: report.submittedUrl.trim(),
        }
      : {
          title: report.articleTitle || undefined,
          text: report.submittedText.trim(),
        };

    setReverifying(true);
    try {
      const { data } = await api.post("/verification/analyze", payload);
      setToast({ message: "Content re-verified successfully.", type: "success" });
      navigate(`/results/${data.id}`);
    } catch (err) {
      setToast({
        message: getApiErrorMessage(err, "Re-verification failed. Please try again."),
        type: "error",
      });
    } finally {
      setReverifying(false);
    }
  };

  const handleDelete = async () => {
    setDeleting(true);
    try {
      await api.delete(`/verification/${id}`);
      navigate("/history");
    } catch (err) {
      setShowDeleteModal(false);
      setToast({
        message: getApiErrorMessage(err, "Could not delete report."),
        type: "error",
      });
    } finally {
      setDeleting(false);
    }
  };

  const supporting = (report?.evidence || []).filter(
    (e) => e.evidenceType === "SUPPORTING"
  );
  const contradicting = (report?.evidence || []).filter(
    (e) => e.evidenceType === "CONTRADICTING"
  );

  return (
    <AppLayout>
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <Link
          to="/history"
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#7B7496] hover:text-[#1F1D2E] transition"
        >
          <ArrowLeft className="w-4 h-4" />
          Back to History
        </Link>

        {report && (
          <div className="flex flex-wrap items-center gap-2.5">
            <button
              onClick={handleReverify}
              disabled={reverifying || downloading || deleting}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-xl border border-[#9B8AD4] bg-[#F1ECF9] text-[#1F1D2E] hover:bg-[#E3D9F4] hover:border-[#6B82B8] text-sm font-semibold active:scale-[0.98] disabled:opacity-55 disabled:pointer-events-none transition-all duration-200"
            >
              <RefreshCw className={`w-4 h-4 text-[#6B82B8] ${reverifying ? "animate-spin" : ""}`} />
              {reverifying ? "Re-verifying..." : "Re-verify"}
            </button>
            <button
              onClick={handleDownloadPdf}
              disabled={downloading || reverifying || deleting}
              className="tl-btn-primary inline-flex items-center gap-2 px-4 py-2 text-sm"
            >
              <FileDown className="w-4 h-4" />
              {downloading ? "Generating PDF..." : "Download PDF"}
            </button>
            <button
              onClick={() => setShowDeleteModal(true)}
              disabled={reverifying || downloading || deleting}
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-[#D48A95] bg-[#F1ECF9] text-[#7B3340] hover:bg-[#D48A95]/20 text-sm font-semibold active:scale-[0.98] disabled:opacity-55 disabled:pointer-events-none transition-all duration-200"
            >
              <Trash2 className="w-4 h-4" />
              Delete
            </button>
          </div>
        )}
      </div>

      {loading && <LoadingSpinner label="Loading verification report..." />}

      {error && (
        <div className="p-5 rounded-2xl bg-[#F1ECF9] border border-[#D48A95] text-[#7B3340] text-sm">
          {error}
        </div>
      )}

      {!loading && report && (
        <div className="space-y-6">
          {/* Limitations Disclosure Banner */}
          {report.limitations && (
            <div className="p-4 rounded-2xl bg-[#F1ECF9] border border-[#D4A57E] flex items-start gap-3">
              <AlertTriangle className="w-5 h-5 text-[#D4A57E] shrink-0 mt-0.5" />
              <div className="text-xs text-[#6D4728] leading-relaxed">
                <p className="font-bold mb-0.5">Verification Limitations &amp; Notices</p>
                <p>{report.limitations}</p>
              </div>
            </div>
          )}

          {/* Header / Overview Card */}
          <div className="tl-card p-6 sm:p-8">
            <div className="flex flex-col md:flex-row md:items-start justify-between gap-6">
              <div className="flex-1 min-w-0">
                <div className="mb-3">
                  <VerdictBadge verdict={report.verdict} size="lg" />
                </div>
                <h1 className="text-2xl font-bold text-[#1F1D2E] leading-snug">
                  {report.articleTitle}
                </h1>

                <div className="mt-3 flex flex-wrap gap-x-5 gap-y-2 text-xs text-[#7B7496]">
                  <span className="inline-flex items-center gap-1.5">
                    <Globe className="w-3.5 h-3.5 text-[#6B82B8]" />
                    Publisher: <strong className="text-[#1F1D2E]">{report.publisher || "Unknown"}</strong>
                  </span>
                  {report.publicationDate && (
                    <span className="inline-flex items-center gap-1.5">
                      <Calendar className="w-3.5 h-3.5 text-[#6B82B8]" />
                      Published: <strong className="text-[#1F1D2E]">{report.publicationDate}</strong>
                    </span>
                  )}
                  <span className="inline-flex items-center gap-1.5">
                    <Calendar className="w-3.5 h-3.5 text-[#6B82B8]" />
                    Verified:{" "}
                    <strong className="text-[#1F1D2E]">
                      {report.createdAt
                        ? new Date(report.createdAt).toLocaleString()
                        : "N/A"}
                    </strong>
                  </span>
                </div>

                {report.submittedUrl && (
                  <a
                    href={report.submittedUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="mt-3 inline-flex items-center gap-1.5 text-xs font-semibold text-[#6B82B8] hover:text-[#1F1D2E] hover:underline break-all"
                  >
                    {report.submittedUrl}
                    <ExternalLink className="w-3.5 h-3.5 shrink-0" />
                  </a>
                )}

                <div className="mt-5 p-4 rounded-xl bg-[#F1ECF9] border border-[#D5C7EE]">
                  <p className="text-xs font-bold uppercase tracking-wide text-[#7B7496] mb-1">
                    Verification Summary
                  </p>
                  <p className="text-sm text-[#1F1D2E] leading-relaxed">
                    {report.summary}
                  </p>
                </div>
              </div>

              {/* Score Gauge */}
              <div className="md:border-l md:border-[#D5C7EE] md:pl-8 flex flex-col items-center justify-center shrink-0">
                <ScoreGauge
                  score={report.credibilityScore}
                  label={report.scoreLabel}
                />
                <p className="mt-2 text-[11px] text-[#7B7496] text-center max-w-[170px]">
                  Indicative evidence-based score, not a scientific probability.
                </p>
              </div>
            </div>

            {/* Score Breakdown */}
            <div className="mt-6 pt-5 border-t border-[#D5C7EE] flex items-start gap-2.5">
              <Scale className="w-4 h-4 text-[#6B82B8] shrink-0 mt-0.5" />
              <p className="text-xs text-[#7B7496] leading-relaxed">
                <strong className="text-[#1F1D2E]">How this score was calculated: </strong>
                {report.scoreExplanation}
              </p>
            </div>
          </div>

          {/* Extracted Claims Analysis */}
          <section className="tl-panel p-6 sm:p-8">
            <h2 className="text-lg font-bold text-[#1F1D2E] mb-4">
              Extracted Claims Analysis ({report.claims?.length || 0})
            </h2>

            {!report.claims || report.claims.length === 0 ? (
              <p className="text-sm text-[#7B7496]">
                No individual claims were extracted for this verification (this can occur if Gemini AI was unavailable or text was short).
              </p>
            ) : (
              <div className="space-y-4">
                {report.claims.map((claim, idx) => (
                  <div
                    key={idx}
                    className="p-4 rounded-xl border border-[#D5C7EE] bg-[#F1ECF9] transition-all duration-200 hover:-translate-y-0.5 hover:shadow-md hover:border-[#9B8AD4]"
                  >
                    <div className="flex flex-wrap items-center gap-2 mb-2">
                      <span
                        className={`text-[11px] font-bold px-2.5 py-0.5 rounded-full border ${
                          ASSESSMENT_STYLES[claim.assessment] ||
                          ASSESSMENT_STYLES.INSUFFICIENT_EVIDENCE
                        }`}
                      >
                        {(claim.assessment || "INSUFFICIENT_EVIDENCE").replace(/_/g, " ")}
                      </span>
                      <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-[#E3D9F4] border border-[#D5C7EE] text-[#7B7496]">
                        {claim.factual ? "Factual Claim" : "Opinion / Subjective"}
                      </span>
                      {claim.suspicious && (
                        <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-[#D4A57E]/25 border border-[#D4A57E] text-[#6D4728]">
                          Needs Extra Scrutiny
                        </span>
                      )}
                    </div>

                    <p className="text-sm font-semibold text-[#1F1D2E]">
                      {idx + 1}. {claim.claimText}
                    </p>
                    {claim.explanation && (
                      <p className="mt-1.5 text-xs text-[#7B7496] leading-relaxed">
                        {claim.explanation}
                      </p>
                    )}

                    {(claim.supportingEvidence?.length > 0 ||
                      claim.contradictingEvidence?.length > 0) && (
                      <div className="mt-3 grid sm:grid-cols-2 gap-3 text-xs">
                        {claim.supportingEvidence?.length > 0 && (
                          <div className="p-2.5 rounded-lg bg-[#8EB9A8]/20 border border-[#8EB9A8] text-[#2B5344]">
                            <p className="font-bold mb-1">Supporting Points</p>
                            <ul className="list-disc list-inside space-y-0.5">
                              {claim.supportingEvidence.map((p, i) => (
                                <li key={i}>{p}</li>
                              ))}
                            </ul>
                          </div>
                        )}
                        {claim.contradictingEvidence?.length > 0 && (
                          <div className="p-2.5 rounded-lg bg-[#D48A95]/20 border border-[#D48A95] text-[#7B3340]">
                            <p className="font-bold mb-1">Contradicting Points</p>
                            <ul className="list-disc list-inside space-y-0.5">
                              {claim.contradictingEvidence.map((p, i) => (
                                <li key={i}>{p}</li>
                              ))}
                            </ul>
                          </div>
                        )}
                      </div>
                    )}

                    {claim.sourceUrls?.length > 0 && (
                      <div className="mt-2.5 flex flex-wrap gap-2">
                        {claim.sourceUrls.map((u, i) => (
                          <a
                            key={i}
                            href={u}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#6B82B8] hover:text-[#1F1D2E] hover:underline bg-[#E3D9F4] px-2 py-0.5 rounded border border-[#D5C7EE] transition"
                          >
                            Source {i + 1} <ExternalLink className="w-3 h-3" />
                          </a>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* Supporting vs Contradicting Comparison */}
          <div className="grid md:grid-cols-2 gap-6">
            <div className="bg-[#E3D9F4] rounded-2xl border border-[#8EB9A8] shadow-sm p-6 transition-all duration-200 hover:-translate-y-1 hover:shadow-lg">
              <div className="flex items-center gap-2 mb-4">
                <CheckCircle2 className="w-5 h-5 text-[#8EB9A8]" />
                <h2 className="text-base font-bold text-[#1F1D2E]">
                  Supporting Evidence ({supporting.length})
                </h2>
              </div>
              {supporting.length === 0 ? (
                <p className="text-xs text-[#7B7496]">
                  No directly supporting sources were classified.
                </p>
              ) : (
                <div className="space-y-3">
                  {supporting.map((ev, i) => (
                    <div key={ev.id || i} className="p-3 rounded-xl bg-[#F1ECF9] border border-[#8EB9A8]/70">
                      <p className="text-xs font-bold text-[#1F1D2E]">{ev.sourceTitle}</p>
                      <p className="text-[11px] text-[#7B7496] mt-0.5">
                        {ev.sourceName} {ev.publicationDate ? `• ${ev.publicationDate}` : ""}
                      </p>
                      <p className="text-xs text-[#1F1D2E] mt-1.5">{ev.description}</p>
                      <a
                        href={ev.sourceUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="mt-2 inline-flex items-center gap-1 text-[11px] font-semibold text-[#2B5344] hover:underline"
                      >
                        Open source <ExternalLink className="w-3 h-3" />
                      </a>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="bg-[#E3D9F4] rounded-2xl border border-[#D48A95] shadow-sm p-6 transition-all duration-200 hover:-translate-y-1 hover:shadow-lg">
              <div className="flex items-center gap-2 mb-4">
                <XCircle className="w-5 h-5 text-[#D48A95]" />
                <h2 className="text-base font-bold text-[#1F1D2E]">
                  Contradicting Evidence ({contradicting.length})
                </h2>
              </div>
              {contradicting.length === 0 ? (
                <p className="text-xs text-[#7B7496]">
                  No directly contradicting sources were classified.
                </p>
              ) : (
                <div className="space-y-3">
                  {contradicting.map((ev, i) => (
                    <div key={ev.id || i} className="p-3 rounded-xl bg-[#F1ECF9] border border-[#D48A95]/70">
                      <p className="text-xs font-bold text-[#1F1D2E]">{ev.sourceTitle}</p>
                      <p className="text-[11px] text-[#7B7496] mt-0.5">
                        {ev.sourceName} {ev.publicationDate ? `• ${ev.publicationDate}` : ""}
                      </p>
                      <p className="text-xs text-[#1F1D2E] mt-1.5">{ev.description}</p>
                      <a
                        href={ev.sourceUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="mt-2 inline-flex items-center gap-1 text-[11px] font-semibold text-[#7B3340] hover:underline"
                      >
                        Open source <ExternalLink className="w-3 h-3" />
                      </a>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* All Retrieved Sources & Credibility Table */}
          <section className="tl-panel overflow-hidden">
            <div className="p-6 border-b border-[#D5C7EE] flex items-start justify-between gap-4">
              <div>
                <h2 className="text-lg font-bold text-[#1F1D2E]">
                  All Retrieved Sources &amp; Citations ({report.evidence?.length || 0})
                </h2>
                <p className="text-xs text-[#7B7496] mt-1">
                  Unfamiliar publishers are not automatically marked unreliable. Evaluate each claim alongside multiple independent sources.
                </p>
              </div>
              <Info className="w-5 h-5 text-[#9B8AD4] shrink-0" />
            </div>

            {!report.evidence || report.evidence.length === 0 ? (
              <p className="p-6 text-sm text-[#7B7496]">
                No external source records were retrieved for this report.
              </p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="bg-[#F1ECF9] text-xs uppercase text-[#7B7496] border-b border-[#D5C7EE]">
                    <tr>
                      <th className="px-5 py-3">Source / Publisher</th>
                      <th className="px-5 py-3">Title &amp; Snippet</th>
                      <th className="px-5 py-3">Category</th>
                      <th className="px-5 py-3">Relevance</th>
                      <th className="px-5 py-3">Date</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#D5C7EE]">
                    {report.evidence.map((ev, idx) => {
                      const badge =
                        EVIDENCE_TYPE_LABELS[ev.evidenceType] ||
                        EVIDENCE_TYPE_LABELS.NEUTRAL;
                      return (
                        <tr key={ev.id || idx} className="hover:bg-[#F1ECF9] transition-colors duration-150">
                          <td className="px-5 py-3.5 font-semibold text-[#1F1D2E] whitespace-nowrap">
                            {ev.sourceName}
                          </td>
                          <td className="px-5 py-3.5 max-w-md">
                            <a
                              href={ev.sourceUrl}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="font-semibold text-[#6B82B8] hover:text-[#1F1D2E] hover:underline inline-flex items-center gap-1"
                            >
                              {ev.sourceTitle || "Open Source"}
                              <ExternalLink className="w-3.5 h-3.5 shrink-0" />
                            </a>
                            {ev.description && (
                              <p className="text-xs text-[#7B7496] mt-0.5 line-clamp-2">
                                {ev.description}
                              </p>
                            )}
                          </td>
                          <td className="px-5 py-3.5 whitespace-nowrap">
                            <span className={`text-xs font-semibold px-2.5 py-0.5 rounded-full border ${badge.classes}`}>
                              {badge.label}
                            </span>
                          </td>
                          <td className="px-5 py-3.5 text-xs font-semibold text-[#7B7496]">
                            {ev.relevance || "—"}
                          </td>
                          <td className="px-5 py-3.5 text-xs text-[#7B7496] whitespace-nowrap">
                            {ev.publicationDate || "N/A"}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </div>
      )}

      <ConfirmModal
        open={showDeleteModal}
        title="Delete verification report?"
        description="This action permanently deletes this report and its collected evidence from your history."
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setShowDeleteModal(false)}
      />

      <Toast
        message={toast.message}
        type={toast.type}
        onClose={() => setToast({ message: "", type: "success" })}
      />
    </AppLayout>
  );
}
