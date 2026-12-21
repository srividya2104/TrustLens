import {
  CheckCircle2,
  AlertTriangle,
  XCircle,
  HelpCircle,
  ShieldCheck,
} from "lucide-react";

const VERDICT_STYLES = {
  VERIFIED: {
    label: "Verified",
    classes: "bg-[#8EB9A8]/25 text-[#2B5344] border-[#8EB9A8]",
    Icon: CheckCircle2,
  },
  MOSTLY_TRUE: {
    label: "Mostly True",
    classes: "bg-[#6B82B8]/20 text-[#304574] border-[#6B82B8]",
    Icon: ShieldCheck,
  },
  MISLEADING: {
    label: "Misleading",
    classes: "bg-[#D4A57E]/25 text-[#6D4728] border-[#D4A57E]",
    Icon: AlertTriangle,
  },
  FALSE: {
    label: "False",
    classes: "bg-[#D48A95]/25 text-[#7B3340] border-[#D48A95]",
    Icon: XCircle,
  },
  UNVERIFIED: {
    label: "Unverified",
    classes: "bg-[#9B8AD4]/20 text-[#453573] border-[#9B8AD4]",
    Icon: HelpCircle,
  },
};

export default function VerdictBadge({ verdict, size = "sm" }) {
  const config = VERDICT_STYLES[verdict] || VERDICT_STYLES.UNVERIFIED;
  const Icon = config.Icon;
  const sizeClass =
    size === "lg"
      ? "px-4 py-1.5 text-sm font-semibold gap-2"
      : "px-2.5 py-0.5 text-xs font-semibold gap-1.5";

  return (
    <span
      className={`inline-flex items-center rounded-full border transition-all duration-200 hover:shadow-sm ${config.classes} ${sizeClass}`}
    >
      <Icon className={size === "lg" ? "w-4 h-4" : "w-3.5 h-3.5"} />
      {config.label}
    </span>
  );
}
