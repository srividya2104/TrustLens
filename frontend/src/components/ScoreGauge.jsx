/**
 * Clean SVG circular gauge showing the indicative credibility score (0-100).
 */
export default function ScoreGauge({ score = 0, label }) {
  const clamped = Math.max(0, Math.min(100, Number(score) || 0));
  const radius = 52;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference - (clamped / 100) * circumference;

  let strokeColor = "#D4A57E"; // muted amber/ochre (31-60)
  let textColor = "text-[#6D4728]";
  let bandText = label || "Needs verification";

  if (clamped <= 30) {
    strokeColor = "#D48A95";
    textColor = "text-[#7B3340]";
    bandText = label || "Low credibility";
  } else if (clamped >= 61) {
    strokeColor = "#8EB9A8";
    textColor = "text-[#2B5344]";
    bandText = label || "Higher credibility";
  }

  return (
    <div className="flex flex-col items-center">
      <div className="relative w-32 h-32 rounded-full bg-[#F1ECF9] border border-[#D5C7EE] p-1 shadow-inner transition-transform duration-200 hover:scale-105">
        <svg className="w-full h-full -rotate-90" viewBox="0 0 128 128">
          <circle
            cx="64"
            cy="64"
            r={radius}
            fill="none"
            stroke="#D5C7EE"
            strokeWidth="11"
          />
          <circle
            cx="64"
            cy="64"
            r={radius}
            fill="none"
            stroke={strokeColor}
            strokeWidth="11"
            strokeLinecap="round"
            strokeDasharray={circumference}
            strokeDashoffset={offset}
            className="transition-all duration-500"
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <span className={`text-3xl font-extrabold ${textColor}`}>
            {clamped}
          </span>
          <span className="text-[11px] font-semibold text-[#7B7496]">
            out of 100
          </span>
        </div>
      </div>
      <span className={`mt-2.5 text-xs font-bold ${textColor}`}>
        {bandText}
      </span>
    </div>
  );
}
