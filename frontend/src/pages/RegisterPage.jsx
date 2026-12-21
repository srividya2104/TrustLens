import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Shield, AlertCircle } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../api/api";

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    name: "",
    email: "",
    password: "",
    confirmPassword: "",
  });
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");

    if (form.name.trim().length < 2) {
      setError("Please enter your full name (at least 2 characters).");
      return;
    }
    if (form.password.length < 8) {
      setError("Password must be at least 8 characters long.");
      return;
    }
    if (form.password !== form.confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setLoading(true);
    try {
      await register(form.name.trim(), form.email.trim(), form.password);
      navigate("/dashboard");
    } catch (err) {
      setError(getApiErrorMessage(err, "Registration failed. Please try again."));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#190B40] flex flex-col items-center justify-center p-4 relative overflow-hidden">
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top,_rgba(155,138,212,0.24),_transparent_65%)]" />

      <Link to="/" className="relative flex items-center gap-2.5 mb-8 group">
        <div className="w-10 h-10 rounded-xl bg-[#9B8AD4] flex items-center justify-center shadow-lg shadow-[#190B40]/50 transition-transform duration-200 group-hover:scale-105">
          <Shield className="w-5 h-5 text-[#190B40]" />
        </div>
        <span className="text-xl font-bold text-[#F1ECF9]">TrustLens</span>
      </Link>

      <div className="relative w-full max-w-md bg-[#E3D9F4] border border-[#D5C7EE] rounded-2xl shadow-2xl shadow-[#190B40]/50 p-8 transition-all duration-200 hover:border-[#9B8AD4]">
        <h1 className="text-2xl font-bold text-[#1F1D2E]">Create your account</h1>
        <p className="mt-1 text-sm text-[#7B7496]">
          Start verifying articles and saving evidence-backed reports.
        </p>

        {error && (
          <div className="mt-5 flex items-start gap-2.5 p-3.5 rounded-xl bg-[#F1ECF9] border border-[#D48A95] text-[#7B3340] text-sm">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-[#D48A95]" />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <div>
            <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
              Full Name
            </label>
            <input
              type="text"
              name="name"
              required
              value={form.name}
              onChange={handleChange}
              placeholder="Asha Rao"
              className="tl-input w-full px-3.5 py-2.5"
            />
          </div>

          <div>
            <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
              Email Address
            </label>
            <input
              type="email"
              name="email"
              required
              value={form.email}
              onChange={handleChange}
              placeholder="you@example.com"
              className="tl-input w-full px-3.5 py-2.5"
            />
          </div>

          <div>
            <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
              Password
            </label>
            <input
              type="password"
              name="password"
              required
              value={form.password}
              onChange={handleChange}
              placeholder="Minimum 8 characters"
              className="tl-input w-full px-3.5 py-2.5"
            />
          </div>

          <div>
            <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
              Confirm Password
            </label>
            <input
              type="password"
              name="confirmPassword"
              required
              value={form.confirmPassword}
              onChange={handleChange}
              placeholder="Re-enter your password"
              className="tl-input w-full px-3.5 py-2.5"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="tl-btn-primary w-full py-2.5 text-sm"
          >
            {loading ? "Creating account..." : "Create Account"}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-[#7B7496]">
          Already have an account?{" "}
          <Link to="/login" className="text-[#6B82B8] font-semibold hover:text-[#1F1D2E] hover:underline">
            Sign In
          </Link>
        </p>
      </div>
    </div>
  );
}
