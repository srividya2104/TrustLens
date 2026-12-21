import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  Link2,
  FileText,
  SearchCheck,
  AlertCircle,
  Loader2,
  ShieldAlert,
} from "lucide-react";
import api, { getApiErrorMessage } from "../api/api";
import AppLayout from "../components/AppLayout";

const PROGRESS_STEPS = [
  "Validating input and extracting article content...",
  "Extracting factual claims with Gemini AI...",
  "Searching Tavily, Google Fact Check, and NewsAPI...",
  "Comparing evidence and computing credibility score...",
];

export default function VerifyPage() {
  const navigate = useNavigate();

  const [mode, setMode] = useState("url"); // "url" | "text"
  const [url, setUrl] = useState("");
  const [title, setTitle] = useState("");
  const [text, setText] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [stepIndex, setStepIndex] = useState(0);

  // Rotate progress steps while verification is running so UI never feels frozen.
  useEffect(() => {
    if (!loading) {
      setStepIndex(0);
      return;
    }
    const timer = setInterval(() => {
      setStepIndex((prev) =>
        prev < PROGRESS_STEPS.length - 1 ? prev + 1 : prev
      );
    }, 3500);
    return () => clearInterval(timer);
  }, [loading]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");

    const payload = { title: title.trim() || undefined };

    if (mode === "url") {
      const trimmedUrl = url.trim();
      if (!trimmedUrl) {
        setError("Please enter a news article URL.");
        return;
      }
      if (!/^https?:\/\/.+/i.test(trimmedUrl)) {
        setError("URL must start with http:// or https://");
        return;
      }
      payload.url = trimmedUrl;
    } else {
      const trimmedText = text.trim();
      if (trimmedText.length < 20) {
        setError("Please paste at least 20 characters of article or claim text.");
        return;
      }
      payload.text = trimmedText;
    }

    setLoading(true);
    try {
      const { data } = await api.post("/verification/analyze", payload);
      navigate(`/results/${data.id}`);
    } catch (err) {
      setError(
        getApiErrorMessage(err, "Verification failed. Please check your input and try again.")
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <AppLayout>
      <div className="max-w-3xl mx-auto">
        <div className="mb-8">
          <h1 className="text-2xl sm:text-3xl font-bold text-[#1F1D2E]">
            New Content Verification
          </h1>
          <p className="mt-1 text-sm text-[#7B7496]">
            Submit a news article URL or paste raw text. TrustLens extracts
            factual claims and verifies them against real external sources.
          </p>
        </div>

        <div className="tl-panel overflow-hidden">
          {/* Mode Tabs */}
          <div className="grid grid-cols-2 border-b border-[#D5C7EE] bg-[#F1ECF9]">
            <button
              type="button"
              onClick={() => {
                setMode("url");
                setError("");
              }}
              className={`flex items-center justify-center gap-2 py-3.5 text-sm font-semibold border-b-2 transition-all duration-200 ${
                mode === "url"
                  ? "border-[#6B82B8] text-[#1F1D2E] bg-[#E3D9F4]"
                  : "border-transparent text-[#7B7496] hover:text-[#1F1D2E] hover:bg-[#E3D9F4]/60"
              }`}
            >
              <Link2 className="w-4 h-4" />
              Article URL
            </button>
            <button
              type="button"
              onClick={() => {
                setMode("text");
                setError("");
              }}
              className={`flex items-center justify-center gap-2 py-3.5 text-sm font-semibold border-b-2 transition-all duration-200 ${
                mode === "text"
                  ? "border-[#6B82B8] text-[#1F1D2E] bg-[#E3D9F4]"
                  : "border-transparent text-[#7B7496] hover:text-[#1F1D2E] hover:bg-[#E3D9F4]/60"
              }`}
            >
              <FileText className="w-4 h-4" />
              Paste Article Text
            </button>
          </div>

          <form onSubmit={handleSubmit} className="p-6 sm:p-8 space-y-5">
            {error && (
              <div className="flex items-start gap-2.5 p-3.5 rounded-xl bg-[#F1ECF9] border border-[#D48A95] text-[#7B3340] text-sm">
                <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-[#D48A95]" />
                <span>{error}</span>
              </div>
            )}

            <div>
              <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
                Article Title{" "}
                <span className="text-[#7B7496] font-normal">(optional)</span>
              </label>
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                disabled={loading}
                maxLength={300}
                placeholder="e.g., Headline of the article you are checking"
                className="tl-input w-full px-3.5 py-2.5"
              />
            </div>

            {mode === "url" ? (
              <div>
                <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
                  News Article URL
                </label>
                <input
                  type="url"
                  value={url}
                  onChange={(e) => setUrl(e.target.value)}
                  disabled={loading}
                  placeholder="https://www.reuters.com/world/..."
                  className="tl-input w-full px-3.5 py-2.5"
                />
                <p className="mt-1.5 text-xs text-[#7B7496]">
                  Public http/https URLs only. Private/localhost URLs are blocked for SSRF protection.
                </p>
              </div>
            ) : (
              <div>
                <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
                  Article Content or Claim Text
                </label>
                <textarea
                  rows={8}
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  disabled={loading}
                  maxLength={50000}
                  placeholder="Paste the news article, social media post, or claim you want TrustLens to verify..."
                  className="tl-input w-full px-3.5 py-2.5 resize-y"
                />
                <div className="mt-1 flex justify-between text-xs text-[#7B7496]">
                  <span>Minimum 20 characters required</span>
                  <span>{text.length.toLocaleString()} / 50,000</span>
                </div>
              </div>
            )}

            {/* Live Analysis Status Banner */}
            {loading && (
              <div className="p-4 rounded-xl bg-[#F1ECF9] border border-[#9B8AD4] flex items-center gap-3">
                <Loader2 className="w-5 h-5 text-[#6B82B8] animate-spin shrink-0" />
                <div>
                  <p className="text-sm font-bold text-[#1F1D2E]">
                    Analyzing content — please keep this tab open
                  </p>
                  <p className="text-xs text-[#7B7496] mt-0.5">
                    {PROGRESS_STEPS[stepIndex]}
                  </p>
                </div>
              </div>
            )}

            <button
              type="submit"
              disabled={loading}
              className="tl-btn-primary w-full inline-flex items-center justify-center gap-2 py-3 text-sm"
            >
              {loading ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  Verifying Content...
                </>
              ) : (
                <>
                  <SearchCheck className="w-4 h-4" />
                  Analyze &amp; Verify Content
                </>
              )}
            </button>
          </form>
        </div>

        {/* Honesty / Limitation Notice */}
        <div className="mt-5 p-4 rounded-xl bg-[#F1ECF9] border border-[#D5C7EE] flex items-start gap-3">
          <ShieldAlert className="w-5 h-5 text-[#9B8AD4] shrink-0 mt-0.5" />
          <p className="text-xs text-[#7B7496] leading-relaxed">
            <strong className="text-[#1F1D2E]">Transparency note:</strong> URL extraction requires{" "}
            <code className="bg-[#E3D9F4] text-[#1F1D2E] px-1.5 py-0.5 rounded border border-[#D5C7EE]">
              TAVILY_API_KEY
            </code>{" "}
            on the backend. If any external API key is not configured or temporarily unavailable,
            TrustLens will clearly disclose the limitation and return{" "}
            <strong className="text-[#1F1D2E]">UNVERIFIED</strong> rather than inventing evidence.
          </p>
        </div>
      </div>
    </AppLayout>
  );
}
