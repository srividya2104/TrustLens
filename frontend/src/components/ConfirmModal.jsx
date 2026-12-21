import { AlertTriangle } from "lucide-react";

export default function ConfirmModal({
  open,
  title = "Confirm Action",
  description,
  confirmLabel = "Delete",
  loading = false,
  onConfirm,
  onCancel,
}) {
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#190B40]/60 backdrop-blur-[2px] p-4">
      <div className="w-full max-w-md rounded-2xl bg-[#E3D9F4] p-6 shadow-2xl border border-[#D5C7EE]">
        <div className="flex items-start gap-3">
          <div className="p-2.5 rounded-xl bg-[#D48A95]/25 text-[#7B3340] border border-[#D48A95] shrink-0">
            <AlertTriangle className="w-5 h-5" />
          </div>
          <div>
            <h3 className="text-lg font-bold text-[#1F1D2E]">{title}</h3>
            <p className="mt-1 text-sm text-[#7B7496]">{description}</p>
          </div>
        </div>
        <div className="mt-6 flex items-center justify-end gap-3">
          <button
            type="button"
            onClick={onCancel}
            disabled={loading}
            className="px-4 py-2 rounded-xl text-sm font-semibold text-[#1F1D2E] bg-[#F1ECF9] hover:bg-[#F8F7FC] border border-[#D5C7EE] hover:border-[#9B8AD4] active:scale-[0.98] disabled:opacity-50 transition-all duration-200"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={onConfirm}
            disabled={loading}
            className="px-4 py-2 rounded-xl text-sm font-semibold text-[#F8F7FC] bg-[#B96A76] hover:bg-[#A15662] shadow-md shadow-[#190B40]/15 active:scale-[0.98] disabled:opacity-50 transition-all duration-200"
          >
            {loading ? "Deleting..." : confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
