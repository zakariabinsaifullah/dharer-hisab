import { useRef } from "react";
import { MotionConfig, motion, useScroll, useTransform, type MotionValue } from "motion/react";
import { ArrowDownLeft, ArrowUpRight, Check } from "lucide-react";
import type { Dict } from "../../i18n";
import { bnDigits, fill, taka, type Lang } from "../../lib/site";

type Line = Dict["khata"]["lines"][number];

/**
 * A notebook page that turns into a tidy ledger as you scroll.
 * The section is tall and the card is sticky, so scrolling drives the change instead of moving the page.
 */
export default function KhataScroll({ t, lang }: { t: Dict["khata"]; lang: Lang }) {
  const ref = useRef<HTMLDivElement>(null);
  const { scrollYProgress: p } = useScroll({ target: ref, offset: ["start start", "end end"] });

  const tilt = useTransform(p, [0, 0.75], [-2.5, 0]);
  const paperFade = useTransform(p, [0.1, 0.75], [1, 0]);
  const cardShadow = useTransform(p, [0, 0.75], ["0 30px 60px -30px rgba(80,60,20,.35)", "0 30px 70px -30px rgba(6,61,46,.4)"]);
  const net = t.lines.reduce((sum, l) => sum + (l.what === "lent" ? 1 : -1) * (l.amount - l.repaid), 0);
  const totalOpacity = useTransform(p, [0.72, 0.85], [0, 1]);
  const totalY = useTransform(p, [0.72, 0.85], [14, 0]);
  const caption = useTransform(p, [0.82, 0.95], [0, 1]);
  const appTitle = useTransform(p, [0.15, 0.5], [0, 1]);

  return (
    <MotionConfig reducedMotion="user">
      <div ref={ref} className="relative h-[260vh]">
        <div className="sticky top-0 flex min-h-dvh items-center py-20 max-sm:pt-20 max-sm:pb-6">
          <div className="mx-auto grid w-full max-w-7xl items-center gap-12 px-5 sm:px-8 lg:grid-cols-[0.9fr_1.1fr]">
            <div>
              <p className="text-sm font-semibold uppercase tracking-[0.18em] text-emerald">{t.kicker}</p>
              <h2 className="mt-4 font-display text-3xl font-bold leading-[1.05] tracking-tight text-balance sm:text-5xl">{t.title}</h2>
              <p className="mt-5 hidden max-w-md text-lg leading-relaxed text-muted sm:block">{t.sub}</p>
              <motion.p style={{ opacity: caption }} className="mt-6 flex max-w-md items-start gap-2 text-[15px] font-medium text-emerald-deep">
                <Check className="mt-0.5 shrink-0" size={18} /> {t.after}
              </motion.p>
              <ProgressRail p={p} />
            </div>

            <motion.div style={{ rotate: tilt, boxShadow: cardShadow }} className="relative overflow-hidden rounded-[28px] border border-line bg-white">
              {/* the paper layer */}
              <motion.div style={{ opacity: paperFade }} className="ruled pointer-events-none absolute inset-0" aria-hidden />
              <div className="relative px-5 pb-6 pt-5 sm:px-8 sm:pl-[72px]">
                <div className="relative h-10">
                  <motion.p style={{ opacity: paperFade }} className="absolute inset-0 font-hand text-[34px] font-bold leading-none text-[#2b4a8b] [transform:rotate(-1.2deg)]">{t.paperTitle}</motion.p>
                  <motion.p style={{ opacity: appTitle }} className="absolute inset-0 font-display text-xl font-bold">{lang === "bn" ? "ধারের হিসাব" : "Dharer Hisab"}</motion.p>
                </div>
                <ul className="mt-1">
                  {t.lines.map((line, i) => <Row key={i} i={i} n={t.lines.length} line={line} p={p} t={t} lang={lang} />)}
                </ul>
                <motion.div style={{ opacity: totalOpacity, y: totalY }} className="mt-4 flex items-center justify-between rounded-2xl bg-emerald-deep px-5 py-4 text-white">
                  <span className="text-[15px] font-medium text-mint">{t.total}</span>
                  <span className="num font-display text-2xl font-bold">{taka(net, lang)}</span>
                </motion.div>
              </div>
            </motion.div>
          </div>
        </div>
      </div>
    </MotionConfig>
  );
}

function Row({ i, n, line, p, t, lang }: { i: number; n: number; line: Line; p: MotionValue<number>; t: Dict["khata"]; lang: Lang }) {
  const start = 0.12 + (i / n) * 0.5;
  const end = start + 0.14;
  const hand = useTransform(p, [start, end], [1, 0]);
  const clean = useTransform(p, [start + 0.03, end + 0.03], [0, 1]);
  const cleanX = useTransform(p, [start + 0.03, end + 0.03], [24, 0]);
  const strike = useTransform(p, [0, 0.12], [0, 1]);
  const stamp = useTransform(p, [end + 0.04, end + 0.08], [1.8, 1]);
  const stampO = useTransform(p, [end + 0.04, end + 0.08], [0, 1]);
  const left = line.amount - line.repaid;
  const lent = line.what === "lent";
  const settled = left === 0;
  const pct = line.repaid / line.amount;
  const num = (x: string) => (lang === "bn" ? bnDigits(x) : x);
  const wobble = [-0.8, 0.6, -0.4, 0.9, -0.6][i % 5];

  return (
    <li className="relative grid h-[68px] items-center border-b border-transparent">
      {/* handwritten */}
      <motion.div style={{ opacity: hand }} className="col-start-1 row-start-1 flex items-baseline gap-3 font-hand text-[27px] leading-none text-[#24407a]" aria-hidden>
        <span style={{ transform: `rotate(${wobble}deg)` }} className="inline-block">{line.who}</span>
        <span className="num relative inline-block font-semibold">
          {num(line.amount.toLocaleString("en-IN"))}
          {line.repaid > 0 && (
            <motion.span style={{ scaleX: strike }} className="absolute left-0 right-0 top-1/2 h-[2px] origin-left -rotate-3 bg-[#c0392b]" />
          )}
        </span>
        <span className="truncate text-[22px] text-[#24407a]/70">{line.note}</span>
      </motion.div>
      {/* ledger row */}
      <motion.div style={{ opacity: clean, x: cleanX }} className="col-start-1 row-start-1 flex items-center gap-3">
        <span className={`grid size-10 shrink-0 place-items-center rounded-full ${lent ? "bg-mint text-emerald" : "bg-amber-soft text-amber"}`}>
          {lent ? <ArrowUpRight size={18} /> : <ArrowDownLeft size={18} />}
        </span>
        <span className="min-w-0 flex-1">
          <span className="block truncate text-[15px] font-semibold">{fill(lent ? t.lent : t.borrowed, line.who, lang)}</span>
          <span className={`mt-1.5 block h-1.5 overflow-hidden rounded-full ${lent ? "bg-mint" : "bg-amber-soft"}`}>
            <span className={`block h-full rounded-full ${lent ? "bg-emerald" : "bg-sun"}`} style={{ width: `${pct * 100}%` }} />
          </span>
        </span>
        <span className="text-right">
          <span className={`num block font-display text-[17px] font-bold ${settled ? "text-muted line-through decoration-1" : lent ? "text-emerald" : "text-amber"}`}>{taka(left || line.amount, lang)}</span>
          {!settled && <span className="block text-[11px] text-muted">{t.left}</span>}
        </span>
        {settled && (
          <motion.span style={{ scale: stamp, opacity: stampO }} className="absolute right-24 top-3 rotate-[-9deg] rounded-md border-2 border-emerald px-2 py-0.5 text-xs font-extrabold uppercase tracking-wider text-emerald sm:right-28">
            {t.settledStamp}
          </motion.span>
        )}
      </motion.div>
    </li>
  );
}

function ProgressRail({ p }: { p: MotionValue<number> }) {
  return (
    <div className="mt-10 hidden h-1 w-48 overflow-hidden rounded-full bg-line lg:block" aria-hidden>
      <motion.div style={{ scaleX: p }} className="h-full origin-left bg-emerald" />
    </div>
  );
}
