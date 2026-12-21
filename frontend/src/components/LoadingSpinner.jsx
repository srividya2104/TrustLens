export default function LoadingSpinner({ label = "Loading..." }) {
  return (
    <div className="flex flex-col items-center justify-center py-16 gap-3">
      <div className="w-9 h-9 rounded-full border-4 border-[#D5C7EE] border-t-[#6B82B8] animate-spin" />
      <p className="text-sm font-semibold text-[#7B7496]">{label}</p>
    </div>
  );
}
