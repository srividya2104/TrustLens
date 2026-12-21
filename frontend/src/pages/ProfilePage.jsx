import { useEffect, useState } from "react";
import { User, Mail, Calendar, FileCheck2, Save, AlertCircle } from "lucide-react";
import api, { getApiErrorMessage } from "../api/api";
import { useAuth } from "../context/AuthContext";
import AppLayout from "../components/AppLayout";
import LoadingSpinner from "../components/LoadingSpinner";
import Toast from "../components/Toast";

export default function ProfilePage() {
  const { updateUser } = useAuth();
  const [profile, setProfile] = useState(null);
  const [name, setName] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [toast, setToast] = useState({ message: "", type: "success" });

  useEffect(() => {
    let active = true;
    const loadProfile = async () => {
      try {
        const { data } = await api.get("/user/profile");
        if (active) {
          setProfile(data);
          setName(data.name || "");
        }
      } catch (err) {
        if (active) setError(getApiErrorMessage(err, "Failed to load profile."));
      } finally {
        if (active) setLoading(false);
      }
    };
    loadProfile();
    return () => {
      active = false;
    };
  }, []);

  const handleSave = async (e) => {
    e.preventDefault();
    setError("");
    if (name.trim().length < 2) {
      setError("Name must be at least 2 characters.");
      return;
    }

    setSaving(true);
    try {
      const { data } = await api.put("/user/profile", { name: name.trim() });
      setProfile(data);
      updateUser({ name: data.name });
      setToast({ message: "Profile updated successfully.", type: "success" });
    } catch (err) {
      setError(getApiErrorMessage(err, "Could not update profile."));
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppLayout>
      <div className="max-w-2xl mx-auto">
        <div className="mb-8">
          <h1 className="text-2xl sm:text-3xl font-bold text-[#1F1D2E]">
            Account Profile
          </h1>
          <p className="mt-1 text-sm text-[#7B7496]">
            View your account details and update your display name.
          </p>
        </div>

        {loading && <LoadingSpinner label="Loading profile..." />}

        {error && (
          <div className="mb-5 p-4 rounded-xl bg-[#F1ECF9] border border-[#D48A95] text-[#7B3340] text-sm flex items-center gap-2">
            <AlertCircle className="w-4 h-4 shrink-0 text-[#D48A95]" />
            {error}
          </div>
        )}

        {!loading && profile && (
          <div className="space-y-6">
            {/* Summary Cards */}
            <div className="grid sm:grid-cols-2 gap-4">
              <div className="tl-card p-5 flex items-center gap-4">
                <div className="w-11 h-11 rounded-xl bg-[#F1ECF9] text-[#6B82B8] border border-[#D5C7EE] flex items-center justify-center shrink-0">
                  <FileCheck2 className="w-5 h-5" />
                </div>
                <div>
                  <p className="text-2xl font-extrabold text-[#1F1D2E]">
                    {profile.totalVerifications}
                  </p>
                  <p className="text-xs font-semibold text-[#7B7496]">
                    Total Verifications
                  </p>
                </div>
              </div>

              <div className="tl-card p-5 flex items-center gap-4">
                <div className="w-11 h-11 rounded-xl bg-[#F1ECF9] text-[#9B8AD4] border border-[#D5C7EE] flex items-center justify-center shrink-0">
                  <Calendar className="w-5 h-5" />
                </div>
                <div>
                  <p className="text-sm font-bold text-[#1F1D2E]">
                    {profile.createdAt
                      ? new Date(profile.createdAt).toLocaleDateString()
                      : "N/A"}
                  </p>
                  <p className="text-xs font-semibold text-[#7B7496]">
                    Member Since
                  </p>
                </div>
              </div>
            </div>

            {/* Edit Profile Form */}
            <form
              onSubmit={handleSave}
              className="tl-panel p-6 sm:p-8 space-y-5"
            >
              <div>
                <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
                  Full Name
                </label>
                <div className="relative">
                  <User className="w-4 h-4 text-[#7B7496] absolute left-3.5 top-1/2 -translate-y-1/2" />
                  <input
                    type="text"
                    required
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    className="tl-input w-full pl-10 pr-3.5 py-2.5"
                  />
                </div>
              </div>

              <div>
                <label className="block text-sm font-semibold text-[#1F1D2E] mb-1">
                  Email Address
                </label>
                <div className="relative">
                  <Mail className="w-4 h-4 text-[#7B7496] absolute left-3.5 top-1/2 -translate-y-1/2" />
                  <input
                    type="email"
                    value={profile.email}
                    disabled
                    className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-[#D5C7EE] bg-[#F1ECF9]/70 text-[#7B7496] text-sm cursor-not-allowed"
                  />
                </div>
                <p className="mt-1 text-xs text-[#7B7496]">
                  Email cannot be changed without identity re-verification.
                </p>
              </div>

              <button
                type="submit"
                disabled={saving}
                className="tl-btn-primary inline-flex items-center gap-2 px-5 py-2.5 text-sm"
              >
                <Save className="w-4 h-4" />
                {saving ? "Saving..." : "Save Changes"}
              </button>
            </form>
          </div>
        )}
      </div>

      <Toast
        message={toast.message}
        type={toast.type}
        onClose={() => setToast({ message: "", type: "success" })}
      />
    </AppLayout>
  );
}
