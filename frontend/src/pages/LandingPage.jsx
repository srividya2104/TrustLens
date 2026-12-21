import { Link } from "react-router-dom";
import {
  Shield,
  SearchCheck,
  FileSearch,
  Scale,
  FileDown,
  Lock,
  Globe,
  ArrowRight,
  CheckCircle2,
  AlertTriangle,
  XCircle,
  HelpCircle,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";

const FEATURES = [
  {
    Icon: FileSearch,
    title: "AI Claim Extraction",
    desc: "Gemini identifies key factual claims separately from opinions, predictions, and sensational phrasing.",
  },
  {
    Icon: Globe,
    title: "Multi-Source Evidence",
    desc: "Cross-checks claims against Tavily Web Search, Google Fact Check Tools, and NewsAPI publishers.",
  },
  {
    Icon: Scale,
    title: "Explainable Scoring",
    desc: "Transparent 0–100 credibility score calculated from independent source agreement and fact-checks.",
  },
  {
    Icon: FileDown,
    title: "PDF Verification Reports",
    desc: "Export formatted, paginated reports with clickable citations, verdicts, and known limitations.",
  },
  {
    Icon: Lock,
    title: "Secure & Private",
    desc: "BCrypt password hashing, stateless JWT auth, SSRF URL protection, and user-isolated history.",
  },
  {
    Icon: SearchCheck,
    title: "Honest Uncertainty",
    desc: "Never fabricates evidence. When proof is insufficient or APIs fail, results are marked Unverified.",
  },
];

const STEPS = [
  {
    step: "01",
    title: "Submit a URL or Text",
    desc: "Paste any news article link (with SSRF safety checks) or raw text you want to investigate.",
  },
  {
    step: "02",
    title: "Extract & Gather Evidence",
    desc: "TrustLens extracts factual claims with Gemini and retrieves real evidence from web, news, and fact-check APIs.",
  },
  {
    step: "03",
    title: "Review Your Report",
    desc: "Inspect supporting vs. contradicting sources, an explainable score, claim verdicts, and download a PDF.",
  },
];

export default function LandingPage() {
  const { isAuthenticated } = useAuth();

  return (
    <div className="min-h-screen bg-[#F8F7FC] text-[#1F1D2E]">
      {/* Header — Deep Midnight Purple */}
      <header className="bg-[#190B40] text-[#F1ECF9] border-b border-[#2D225A] sticky top-0 z-30 shadow-md shadow-[#190B40]/20">
        <div className="max-w-6xl mx-auto px-6 h-16 flex items-center justify-between">
          <Link to="/" className="flex items-center gap-2.5 group">
            <div className="w-9 h-9 rounded-xl bg-[#9B8AD4] flex items-center justify-center shadow-lg shadow-[#190B40]/50 transition-transform duration-200 group-hover:scale-105">
              <Shield className="w-5 h-5 text-[#190B40]" />
            </div>
            <span className="text-lg font-bold tracking-tight text-[#F1ECF9]">
              TrustLens
            </span>
          </Link>

          <nav className="hidden md:flex items-center gap-8 text-sm text-[#9B95B5]">
            <a href="#how-it-works" className="hover:text-[#F1ECF9] transition-colors duration-200">
              How It Works
            </a>
            <a href="#features" className="hover:text-[#F1ECF9] transition-colors duration-200">
              Features
            </a>
            <a href="#verdicts" className="hover:text-[#F1ECF9] transition-colors duration-200">
              Verdicts
            </a>
          </nav>

          <div className="flex items-center gap-3">
            {isAuthenticated ? (
              <Link
                to="/dashboard"
                className="tl-btn-primary px-4 py-2 text-sm"
              >
                Open Dashboard
              </Link>
            ) : (
              <>
                <Link
                  to="/login"
                  className="px-3.5 py-2 text-sm font-medium text-[#9B95B5] hover:text-[#F1ECF9] transition-colors duration-200"
                >
                  Sign In
                </Link>
                <Link
                  to="/register"
                  className="tl-btn-primary px-4 py-2 text-sm"
                >
                  Get Started
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Hero Section — Deep Midnight Purple */}
      <section className="relative overflow-hidden bg-[#190B40] text-[#F1ECF9]">
        <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top,_rgba(155,138,212,0.28),_transparent_62%)]" />
        <div className="relative max-w-6xl mx-auto px-6 py-24 md:py-28 text-center">
          <span className="inline-flex items-center gap-2 px-3.5 py-1 rounded-full bg-[#2D225A] border border-[#9B8AD4]/40 text-[#E3D9F4] text-xs font-semibold mb-6">
            <Shield className="w-3.5 h-3.5 text-[#9B8AD4]" />
            Evidence-Backed AI Content Verification
          </span>

          <h1 className="text-4xl sm:text-5xl md:text-6xl font-extrabold tracking-tight leading-tight max-w-4xl mx-auto text-[#F1ECF9]">
            Verify News Before You{" "}
            <span className="bg-gradient-to-r from-[#E3D9F4] to-[#9B8AD4] bg-clip-text text-transparent">
              Trust or Share It
            </span>
          </h1>

          <p className="mt-6 text-lg text-[#9B95B5] max-w-2xl mx-auto leading-relaxed">
            TrustLens analyzes online articles and claims by extracting factual
            statements, cross-checking real external sources, comparing
            supporting and contradicting evidence, and generating explainable
            verification reports.
          </p>

          <div className="mt-9 flex flex-col sm:flex-row items-center justify-center gap-4">
            <Link
              to={isAuthenticated ? "/verify" : "/register"}
              className="tl-btn-primary w-full sm:w-auto inline-flex items-center justify-center gap-2 px-7 py-3.5"
            >
              Start Verifying Free
              <ArrowRight className="w-4 h-4" />
            </Link>
            <a
              href="#how-it-works"
              className="w-full sm:w-auto inline-flex items-center justify-center px-7 py-3.5 rounded-xl bg-[#2D225A] hover:bg-[#3A2D70] border border-[#9B8AD4]/40 text-[#F1ECF9] font-semibold active:scale-[0.98] transition-all duration-200"
            >
              See How It Works
            </a>
          </div>
        </div>
      </section>

      {/* How It Works — Very Pale Lavender */}
      <section id="how-it-works" className="py-20 bg-[#F8F7FC] border-b border-[#E3D9F4]">
        <div className="max-w-6xl mx-auto px-6">
          <div className="text-center max-w-2xl mx-auto">
            <h2 className="text-3xl font-bold text-[#1F1D2E]">How TrustLens Works</h2>
            <p className="mt-3 text-[#7B7496]">
              No blind AI guesses — every assessment is anchored to real retrieved sources.
            </p>
          </div>

          <div className="mt-14 grid md:grid-cols-3 gap-8">
            {STEPS.map((item) => (
              <div key={item.step} className="tl-card p-7">
                <span className="inline-block text-xs font-bold px-2.5 py-1 rounded-lg bg-[#F1ECF9] text-[#6B82B8] border border-[#D5C7EE] mb-4">
                  STEP {item.step}
                </span>
                <h3 className="text-lg font-bold text-[#1F1D2E]">{item.title}</h3>
                <p className="mt-2 text-sm text-[#7B7496] leading-relaxed">
                  {item.desc}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Features — Soft Lighter Lavender */}
      <section id="features" className="py-20 bg-[#F1ECF9]">
        <div className="max-w-6xl mx-auto px-6">
          <div className="text-center max-w-2xl mx-auto">
            <h2 className="text-3xl font-bold text-[#1F1D2E]">
              Built for Transparency &amp; Speed
            </h2>
            <p className="mt-3 text-[#7B7496]">
              Designed to help students, journalists, and everyday readers evaluate online claims critically.
            </p>
          </div>

          <div className="mt-14 grid sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {FEATURES.map(({ Icon, title, desc }) => (
              <div key={title} className="tl-card p-6">
                <div className="w-10 h-10 rounded-xl bg-[#F1ECF9] text-[#6B82B8] border border-[#D5C7EE] flex items-center justify-center mb-4">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="font-bold text-[#1F1D2E]">{title}</h3>
                <p className="mt-2 text-sm text-[#7B7496] leading-relaxed">{desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Verdict Categories — Deep Midnight Purple */}
      <section id="verdicts" className="py-16 bg-[#190B40] text-[#F1ECF9]">
        <div className="max-w-6xl mx-auto px-6">
          <div className="text-center max-w-xl mx-auto">
            <h2 className="text-2xl sm:text-3xl font-bold text-[#F1ECF9]">
              Clear, Cautious Verdict Categories
            </h2>
            <p className="mt-2 text-sm text-[#9B95B5]">
              TrustLens uses five calibrated verdicts and treats missing evidence with honesty.
            </p>
          </div>

          <div className="mt-10 grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <div className="rounded-xl p-4 bg-[#2D225A]/80 border border-[#8EB9A8]/50 transition-all duration-200 hover:-translate-y-1 hover:border-[#8EB9A8]">
              <CheckCircle2 className="w-5 h-5 text-[#8EB9A8] mb-2" />
              <p className="font-bold text-sm text-[#F1ECF9]">VERIFIED</p>
              <p className="text-xs text-[#9B95B5] mt-1">
                Corroborated by multiple independent reliable sources.
              </p>
            </div>
            <div className="rounded-xl p-4 bg-[#2D225A]/80 border border-[#6B82B8]/50 transition-all duration-200 hover:-translate-y-1 hover:border-[#6B82B8]">
              <Shield className="w-5 h-5 text-[#6B82B8] mb-2" />
              <p className="font-bold text-sm text-[#F1ECF9]">MOSTLY TRUE</p>
              <p className="text-xs text-[#9B95B5] mt-1">
                Largely supported with minor caveats or missing detail.
              </p>
            </div>
            <div className="rounded-xl p-4 bg-[#2D225A]/80 border border-[#D4A57E]/50 transition-all duration-200 hover:-translate-y-1 hover:border-[#D4A57E]">
              <AlertTriangle className="w-5 h-5 text-[#D4A57E] mb-2" />
              <p className="font-bold text-sm text-[#F1ECF9]">MISLEADING</p>
              <p className="text-xs text-[#9B95B5] mt-1">
                Contains partial truths, missing context, or conflicting reports.
              </p>
            </div>
            <div className="rounded-xl p-4 bg-[#2D225A]/80 border border-[#D48A95]/50 transition-all duration-200 hover:-translate-y-1 hover:border-[#D48A95]">
              <XCircle className="w-5 h-5 text-[#D48A95] mb-2" />
              <p className="font-bold text-sm text-[#F1ECF9]">FALSE</p>
              <p className="text-xs text-[#9B95B5] mt-1">
                Directly contradicted by multiple sources or fact-checks.
              </p>
            </div>
            <div className="rounded-xl p-4 bg-[#2D225A]/80 border border-[#9B8AD4]/50 transition-all duration-200 hover:-translate-y-1 hover:border-[#9B8AD4]">
              <HelpCircle className="w-5 h-5 text-[#9B8AD4] mb-2" />
              <p className="font-bold text-sm text-[#F1ECF9]">UNVERIFIED</p>
              <p className="text-xs text-[#9B95B5] mt-1">
                Insufficient external evidence available to confirm or refute.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Footer — Pale Lavender */}
      <footer className="bg-[#F8F7FC] border-t border-[#E3D9F4] py-10">
        <div className="max-w-6xl mx-auto px-6 flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="flex items-center gap-2">
            <Shield className="w-5 h-5 text-[#9B8AD4]" />
            <span className="font-bold text-[#1F1D2E]">TrustLens</span>
            <span className="text-xs text-[#7B7496]">
              • AI-Powered Fake News &amp; Content Verification
            </span>
          </div>
          <p className="text-xs text-[#7B7496] text-center sm:text-right">
            Credibility scores are indicative evidence-based assessments, not proven probabilities.
          </p>
        </div>
      </footer>
    </div>
  );
}
