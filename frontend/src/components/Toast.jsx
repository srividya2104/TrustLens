import { X, CheckCircle2, AlertCircle } from "lucide-react";

export default function Toast({ message, type = "success", onClose }) {
  if (!message) return null;

  const isError = type === "error";
  return (
    <div
      className={`fixed bottom-5 right-5 z-50 flex items-center gap-3 px-4 py-3 rounded-xl border shadow-lg shadow-[#190B40]/15 max-w-md transition-all duration-200 ${
        isError
          ? "bg-[#F8F7FC] border-[#D48A95] text-[#7B3340]"
          : "bg-[#F8F7FC] border-[#8EB9A8] text-[#2B5344]"
      }`}
    >
      {isError ? (
        <AlertCircle className="w-5 h-5 shrink-0 text-[#D48A95]" />
      ) : (
        <CheckCircle2 className="w-5 h-5 shrink-0 text-[#8EB9A8]" />
      )}
      <p className="text-sm font-semibold">{message}</p>
      {onClose && (
        <button
          onClick={onClose}
          className="ml-auto p-1 rounded-lg hover:bg-[#E3D9F4] transition"
          aria-label="Close notification"
        >
          <X className="w-4 h-4" />
        </button>
      )}
    </div>
  );
}
