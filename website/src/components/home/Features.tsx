import { useEffect, useRef, useState } from "react";
import { AnimatePresence, MotionConfig, motion, useInView } from "motion/react";
import { BellRing, Check, FileJson, Moon, Search, Sun, Clock3 } from "lucide-react";
import type { Dict } from "../../i18n";
import { bnDigits, fill, taka, type Lang } from "../../lib/site";

type T = Dict["features"];
const ease = [0.16, 1, 0.3, 1] as const;

export default function Features({ t, demo, lang, settled }: { t: T; demo: Dict["hero"]["demo"]; lang: Lang; settled: string }) {
  const c = t.cards;
  return (
    <MotionConfig reducedMotion="user">
      <div className="grid gap-4 md:grid-cols-6">
        <Card className="md:col-span-3" title={c.reminders.title} body={c.reminders.body} delay={0}><Reminders demo={demo} lang={lang} /></Card>
        <Card className="md:col-span-3" title={c.partial.title} body={c.partial.body} delay={0.05}><Partial steps={c.partial.steps} settled={settled} lang={lang} /></Card>
        <Card className="md:col-span-2" title={c.search.title} body={c.search.body} delay={0}><SearchDemo q={c.search.query} results={c.search.results} /></Card>
        <Card className="md:col-span-2" title={c.digits.title} body={c.digits.body} delay={0.05}><Digits /></Card>
        <DarkCard t={c.dark} lang={lang} />
        <Card className="md:col-span-3" title={c.people.title} body={c.people.body} delay={0}><People names={demo.people} lang={lang} /></Card>
        <Card className="md:col-span-3" title={c.backup.title} body={c.backup.body} delay={0.05}><Backup file={c.backup.file} checks={c.backup.checks} /></Card>
      </div>
    </MotionConfig>
  );
}

function Card({ className = "", title, body, children, delay }: { className?: string; title: string; body: string; children: React.ReactNode; delay: number }) {
  return (
    <motion.article
      initial={{ opacity: 0, y: 28 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, margin: "-8% 0px" }}
      transition={{ duration: 0.8, ease, delay }}
      className={`group flex flex-col overflow-hidden rounded-[28px] border border-line bg-white ${className}`}
    >
      <div className="relative min-h-[210px] flex-1 overflow-hidden bg-[linear-gradient(180deg,#f7faf8,#fff)] p-6">{children}</div>
      <div className="border-t border-line/70 p-6 pt-5">
        <h3 className="font-display text-xl font-bold tracking-tight">{title}</h3>
        <p className="mt-2 text-[15px] leading-relaxed text-muted">{body}</p>
      </div>
    </motion.article>
  );
}

/* Notifications that stack in, one after another. */
function Reminders({ demo, lang }: { demo: Dict["hero"]["demo"]; lang: Lang }) {
  const ref = useRef<HTMLDivElement>(null);
  const inView = useInView(ref, { margin: "-20% 0px" });
  const [k, setK] = useState(0);
  useEffect(() => {
    if (!inView) return;
    const id = setInterval(() => setK((v) => v + 1), 2600);
    return () => clearInterval(id);
  }, [inView]);
  const items = [
    { title: demo.notifTitle, body: demo.notifBody, icon: BellRing, tone: "bg-emerald" },
    { title: fill(demo.owes, demo.people[1], lang, taka(3000, lang)), body: demo.late, icon: Clock3, tone: "bg-ruby" },
    { title: fill(demo.youOwe, demo.people[2], lang, taka(6000, lang)), body: demo.daysLeft, icon: BellRing, tone: "bg-amber" },
  ];
  const shown = [0, 1, 2].map((i) => items[(k + i) % items.length]);
  return (
    <div ref={ref} className="relative mx-auto flex h-full max-w-sm flex-col justify-center gap-2.5" aria-hidden>
      <AnimatePresence initial={false} mode="popLayout">
        {shown.map((it, i) => (
          <motion.div key={`${k + i}`} layout initial={{ opacity: 0, y: -24, scale: 0.95 }} animate={{ opacity: 1 - i * 0.28, y: 0, scale: 1 - i * 0.04 }} exit={{ opacity: 0, y: 20, scale: 0.9 }} transition={{ duration: 0.6, ease }}
            className="flex items-start gap-3 rounded-2xl border border-line bg-white p-3.5 shadow-[0_10px_30px_-18px_rgba(16,35,27,.4)]">
            <span className={`grid size-9 shrink-0 place-items-center rounded-xl text-white ${it.tone}`}><it.icon size={16} /></span>
            <span className="min-w-0">
              <span className="block truncate text-[14px] font-semibold">{it.title}</span>
              <span className="block truncate text-[12.5px] text-muted">{it.body}</span>
            </span>
            <span className="ml-auto text-[11px] text-muted">{lang === "bn" ? "সকাল ৯:০০" : "9:00 AM"}</span>
          </motion.div>
        ))}
      </AnimatePresence>
    </div>
  );
}

/* Repayments arrive one by one and the bar fills. */
function Partial({ steps, settled, lang }: { steps: string[]; settled: string; lang: Lang }) {
  const ref = useRef<HTMLDivElement>(null);
  const inView = useInView(ref, { once: false, margin: "-25% 0px" });
  const fills = [0, 30, 50, 100];
  const [i, setI] = useState(0);
  useEffect(() => {
    if (!inView) { setI(0); return; }
    const id = setInterval(() => setI((v) => (v + 1) % (steps.length + 1)), 1100);
    return () => clearInterval(id);
  }, [inView, steps.length]);
  const step = Math.min(i, steps.length - 1);
  return (
    <div ref={ref} className="flex h-full flex-col justify-center gap-4" aria-hidden>
      <div className="flex flex-wrap gap-2">
        {steps.map((s, idx) => (
          <motion.span key={s} animate={{ opacity: idx <= step ? 1 : 0.25, y: idx <= step ? 0 : 6 }} transition={{ duration: 0.5, ease }}
            className={`num rounded-full px-3 py-1.5 text-[13px] font-semibold ${idx === 0 ? "bg-ink text-paper" : "bg-mint text-emerald-deep"}`}>
            {s}
          </motion.span>
        ))}
      </div>
      <div className="h-3 overflow-hidden rounded-full bg-mint">
        <motion.div className="h-full rounded-full bg-gradient-to-r from-emerald to-emerald-bright" animate={{ width: `${fills[step]}%` }} transition={{ duration: 0.8, ease }} />
      </div>
      <motion.span key={step === steps.length - 1 ? "done" : "open"} initial={{ scale: 1.6, opacity: 0, rotate: -12 }} animate={{ scale: 1, opacity: 1, rotate: -6 }} transition={{ type: "spring", stiffness: 300, damping: 16 }}
        className={`self-start rounded-md border-2 px-2.5 py-0.5 text-xs font-extrabold uppercase tracking-wider ${step === steps.length - 1 ? "border-emerald text-emerald" : "border-amber/70 text-amber"}`}>
        {step === steps.length - 1 ? `✓ ${settled}` : lang === "bn" ? bnDigits(`${fills[step]}%`) : `${fills[step]}%`}
      </motion.span>
    </div>
  );
}

/* Types a query, then the matching rows appear. */
function SearchDemo({ q, results }: { q: string; results: string[] }) {
  const ref = useRef<HTMLDivElement>(null);
  const inView = useInView(ref, { margin: "-20% 0px" });
  const chars = Array.from(q);
  const [n, setN] = useState(0);
  useEffect(() => {
    if (!inView) return;
    const id = setInterval(() => setN((v) => (v >= chars.length + 6 ? 0 : v + 1)), 220);
    return () => clearInterval(id);
  }, [inView, chars.length]);
  const typed = chars.slice(0, Math.min(n, chars.length)).join("");
  const done = n >= chars.length;
  return (
    <div ref={ref} className="flex h-full flex-col gap-3" aria-hidden>
      <div className="flex items-center gap-2 rounded-xl border border-line bg-white px-3 py-2.5 text-[14px]">
        <Search size={15} className="text-muted" />
        <span>{typed}</span>
        <span className="h-4 w-[2px] animate-pulse bg-emerald" />
      </div>
      <AnimatePresence>
        {done && results.map((r, i) => (
          <motion.div key={r} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} transition={{ delay: i * 0.12, duration: 0.4 }}
            className="rounded-xl bg-mint/60 px-3 py-2 text-[13px] font-medium text-emerald-deep">
            {r.split(q).flatMap((part, j, arr) => (j < arr.length - 1 ? [part, <mark key={j} className="rounded bg-sun/40 px-0.5 text-ink">{q}</mark>] : [part]))}
          </motion.div>
        ))}
      </AnimatePresence>
    </div>
  );
}

/* Tap to flip between Bangla and English digits, and lakh and international grouping. */
function Digits() {
  const [bangla, setBangla] = useState(true);
  const [lakh, setLakh] = useState(true);
  const value = 1250000;
  const grouped = lakh ? taka(value) : `৳${value.toLocaleString("en-US")}`;
  const shown = bangla ? bnDigits(grouped) : grouped;
  return (
    <div className="flex h-full flex-col items-center justify-center gap-5">
      <AnimatePresence mode="wait">
        <motion.p key={shown} initial={{ rotateX: 90, opacity: 0 }} animate={{ rotateX: 0, opacity: 1 }} exit={{ rotateX: -90, opacity: 0 }} transition={{ duration: 0.35 }}
          className="num font-display text-[34px] font-extrabold tracking-tight text-emerald-deep" aria-live="polite">
          {shown}
        </motion.p>
      </AnimatePresence>
      <div className="flex gap-2">
        <Toggle on={bangla} onClick={() => setBangla((v) => !v)} a="১২৩" b="123" />
        <Toggle on={lakh} onClick={() => setLakh((v) => !v)} a="1,00,000" b="100,000" />
      </div>
    </div>
  );
}

function Toggle({ on, onClick, a, b }: { on: boolean; onClick: () => void; a: string; b: string }) {
  return (
    <button type="button" onClick={onClick} aria-pressed={on} className="relative flex rounded-full border border-line bg-white p-1 text-[12px] font-semibold">
      <motion.span layout className="absolute inset-y-1 rounded-full bg-emerald" style={{ left: on ? 4 : "50%", right: on ? "50%" : 4 }} transition={{ type: "spring", stiffness: 400, damping: 30 }} />
      <span className={`relative z-10 px-3 py-1 transition-colors ${on ? "text-white" : "text-muted"}`}>{a}</span>
      <span className={`relative z-10 px-3 py-1 transition-colors ${!on ? "text-white" : "text-muted"}`}>{b}</span>
    </button>
  );
}

/* The whole card switches theme. */
function DarkCard({ t, lang }: { t: T["cards"]["dark"]; lang: Lang }) {
  const [dark, setDark] = useState(false);
  return (
    <motion.article
      initial={{ opacity: 0, y: 28 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, margin: "-8% 0px" }} transition={{ duration: 0.8, ease, delay: 0.1 }}
      animate={{ backgroundColor: dark ? "#0f1a15" : "#ffffff", color: dark ? "#e4efe9" : "#10231b" }}
      className="flex flex-col overflow-hidden rounded-[28px] border border-line md:col-span-2"
    >
      <div className="relative grid min-h-[210px] flex-1 place-items-center p-6">
        <button type="button" onClick={() => setDark((v) => !v)} aria-pressed={dark} aria-label={t.toggle}
          className={`relative h-14 w-28 rounded-full p-1.5 transition-colors ${dark ? "bg-emerald-bright/30" : "bg-mint"}`}>
          <motion.span layout transition={{ type: "spring", stiffness: 500, damping: 30 }}
            className={`grid size-11 place-items-center rounded-full shadow-md ${dark ? "ml-auto bg-[#1c2a24] text-[#7ee0b5]" : "bg-white text-sun"}`}>
            {dark ? <Moon size={20} /> : <Sun size={20} />}
          </motion.span>
        </button>
        <motion.div animate={{ backgroundColor: dark ? "#16231d" : "#f2f8f5" }} className="absolute bottom-5 left-6 right-6 flex items-center justify-between rounded-xl px-4 py-2.5 text-sm">
          <span className="opacity-75">{lang === "bn" ? "আপনি পাবেন" : "You will receive"}</span>
          <span className={`num font-display font-bold ${dark ? "text-[#7ee0b5]" : "text-emerald"}`}>{taka(12000, lang)}</span>
        </motion.div>
      </div>
      <div className={`border-t p-6 pt-5 ${dark ? "border-white/10" : "border-line/70"}`}>
        <h3 className="font-display text-xl font-bold tracking-tight">{t.title}</h3>
        <p className={`mt-2 text-[15px] leading-relaxed ${dark ? "text-[#a9bdb3]" : "text-muted"}`}>{t.body}</p>
      </div>
    </motion.article>
  );
}

/* People with their net balance; hovering one lifts it. */
function People({ names, lang }: { names: string[]; lang: Lang }) {
  const nets = [5000, 3000, -6000, 0, 4000];
  const colors = ["#0b7d5a", "#16a577", "#c4620c", "#5a6a62", "#0a684c"];
  return (
    <div className="flex h-full flex-col justify-center gap-2" aria-hidden>
      {names.slice(0, 4).map((name, i) => (
        <motion.div key={name} whileHover={{ x: 6 }} initial={{ opacity: 0, x: -20 }} whileInView={{ opacity: 1, x: 0 }} viewport={{ once: true }} transition={{ delay: 0.1 * i, duration: 0.6, ease }}
          className="flex items-center gap-3 rounded-2xl border border-line/80 bg-white px-3 py-2">
          <span className="grid size-9 place-items-center rounded-full text-sm font-bold text-white" style={{ background: colors[i] }}>{name.slice(0, 1)}</span>
          <span className="text-[14.5px] font-semibold">{name}</span>
          <span className={`num ml-auto font-display text-[15px] font-bold ${nets[i] > 0 ? "text-emerald" : nets[i] < 0 ? "text-amber" : "text-muted"}`}>
            {nets[i] === 0 ? <Check size={16} /> : taka(Math.abs(nets[i]), lang)}
          </span>
        </motion.div>
      ))}
    </div>
  );
}

/* A backup file passes its checks. */
function Backup({ file, checks }: { file: string; checks: string[] }) {
  return (
    <div className="flex h-full flex-col items-center justify-center gap-4 sm:flex-row sm:justify-start sm:gap-6" aria-hidden>
      <motion.div initial={{ y: 20, rotate: -8, opacity: 0 }} whileInView={{ y: 0, rotate: -4, opacity: 1 }} viewport={{ once: true }} transition={{ type: "spring", stiffness: 120, damping: 14 }}
        className="relative grid h-32 w-24 shrink-0 place-items-center rounded-2xl border border-line bg-white shadow-[0_18px_40px_-20px_rgba(16,35,27,.45)]">
        <FileJson size={34} className="text-emerald" />
        <span className="absolute bottom-2 max-w-[84px] truncate text-[9px] text-muted">{file}</span>
      </motion.div>
      <ul className="space-y-2">
        {checks.map((c, i) => (
          <motion.li key={c} initial={{ opacity: 0, x: 12 }} whileInView={{ opacity: 1, x: 0 }} viewport={{ once: true }} transition={{ delay: 0.35 + i * 0.25, duration: 0.5 }}
            className="flex items-center gap-2 text-[14px] font-medium">
            <span className="grid size-6 place-items-center rounded-full bg-emerald text-white"><Check size={13} strokeWidth={3} /></span>{c}
          </motion.li>
        ))}
      </ul>
    </div>
  );
}
