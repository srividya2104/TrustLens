import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import {
  Shield,
  LayoutDashboard,
  SearchCheck,
  History,
  User,
  LogOut,
  Menu,
  X,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";

const NAV_ITEMS = [
  { to: "/dashboard", label: "Dashboard", Icon: LayoutDashboard },
  { to: "/verify", label: "New Verification", Icon: SearchCheck },
  { to: "/history", label: "History", Icon: History },
  { to: "/profile", label: "Profile", Icon: User },
];

export default function AppLayout({ children }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  const initials = (user?.name || "U")
    .split(" ")
    .map((p) => p[0])
    .join("")
    .slice(0, 2)
    .toUpperCase();

  return (
    <div className="min-h-screen bg-[#F8F7FC] text-[#1F1D2E] flex">
      {/* Mobile backdrop */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-30 bg-[#190B40]/60 backdrop-blur-[2px] lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Left Sidebar — Deep Midnight Purple */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 bg-[#190B40] text-[#F1ECF9] flex flex-col border-r border-[#2D225A] shadow-xl shadow-[#190B40]/20 transition-transform duration-200 lg:translate-x-0 lg:static lg:z-auto ${
          sidebarOpen ? "translate-x-0" : "-translate-x-full"
        }`}
      >
        {/* Brand */}
        <div className="h-16 px-5 flex items-center justify-between border-b border-[#2D225A]">
          <Link to="/dashboard" className="flex items-center gap-2.5 group">
            <div className="w-9 h-9 rounded-xl bg-[#9B8AD4] flex items-center justify-center shadow-lg shadow-[#190B40]/50 transition-transform duration-200 group-hover:scale-105">
              <Shield className="w-5 h-5 text-[#190B40]" />
            </div>
            <div>
              <p className="font-bold text-[#F1ECF9] leading-tight">TrustLens</p>
              <p className="text-[10px] text-[#9B95B5] tracking-wide uppercase">
                Verification Suite
              </p>
            </div>
          </Link>
          <button
            className="lg:hidden text-[#9B95B5] hover:text-[#F1ECF9] p-1 rounded-lg hover:bg-[#2D225A] transition"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close menu"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation */}
        <nav className="flex-1 px-3 py-5 space-y-1.5">
          {NAV_ITEMS.map(({ to, label, Icon }) => (
            <NavLink
              key={to}
              to={to}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 ${
                  isActive
                    ? "bg-[#2D225A] text-[#F1ECF9] shadow-sm shadow-[#190B40]/40"
                    : "text-[#9B95B5] hover:bg-[#2D225A]/70 hover:text-[#F1ECF9] hover:translate-x-0.5"
                }`
              }
            >
              <Icon className="w-4 h-4 shrink-0" />
              {label}
            </NavLink>
          ))}
        </nav>

        {/* User footer */}
        <div className="p-4 border-t border-[#2D225A]">
          <div className="flex items-center gap-3 mb-3 px-1">
            <div className="w-9 h-9 rounded-full bg-[#9B8AD4]/25 border border-[#9B8AD4]/50 text-[#F1ECF9] font-bold text-xs flex items-center justify-center shrink-0">
              {initials}
            </div>
            <div className="min-w-0">
              <p className="text-sm font-semibold text-[#F1ECF9] truncate">
                {user?.name || "User"}
              </p>
              <p className="text-xs text-[#9B95B5] truncate">{user?.email}</p>
            </div>
          </div>
          <button
            onClick={handleLogout}
            className="w-full flex items-center justify-center gap-2 px-3 py-2 rounded-xl text-sm font-medium text-[#9B95B5] bg-[#2D225A]/60 hover:bg-[#D48A95]/20 hover:text-[#F1ECF9] border border-[#2D225A] hover:border-[#D48A95]/50 active:scale-[0.98] transition-all duration-200"
          >
            <LogOut className="w-4 h-4" />
            Sign Out
          </button>
        </div>
      </aside>

      {/* Main Content — Very Pale Lavender */}
      <div className="flex-1 flex flex-col min-w-0 bg-[#F8F7FC]">
        {/* Top bar */}
        <header className="h-16 bg-[#F8F7FC]/95 backdrop-blur-sm border-b border-[#E3D9F4] px-4 sm:px-8 flex items-center justify-between sticky top-0 z-20">
          <div className="flex items-center gap-3">
            <button
              className="lg:hidden p-2 rounded-lg text-[#1F1D2E] hover:bg-[#E3D9F4] transition"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <span className="text-xs font-semibold px-3 py-1 rounded-full bg-[#E3D9F4] text-[#1F1D2E] border border-[#D5C7EE]">
              AI-Assisted Fact Verification
            </span>
          </div>

          <Link
            to="/verify"
            className="tl-btn-primary inline-flex items-center gap-2 px-4 py-2 text-sm"
          >
            <SearchCheck className="w-4 h-4" />
            <span className="hidden sm:inline">Verify Content</span>
          </Link>
        </header>

        <main className="flex-1 p-4 sm:p-8 max-w-6xl w-full mx-auto">
          {children}
        </main>
      </div>
    </div>
  );
}
