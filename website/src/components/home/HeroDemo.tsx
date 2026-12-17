import { useEffect, useRef, useState } from "react";
import { AnimatePresence, MotionConfig, motion, useMotionValue, useSpring, useTransform } from "motion/react";
import { ArrowDownLeft, ArrowUpRight, BellRing, HandCoins } from "lucide-react";
import type { Dict } from "../../i18n";
import { bnDigits, fill, taka, type Lang } from "../../lib/site";
import { Taka } from "./anim";

type Activity = { id: number; kind: "lent" | "borrowed" | "repaid"; who: string; amount: number };
type Action = "lend" | "borrow" | "repay";
const START = { lent: 45000, back: 33000, borrowed: 10000, paid: 2000 };
// The demo plays this on a loop, then quietly returns to START and starts again.
const SCRIPT: Action[] = ["lend", "repay", "repay", "borrow", "repay", "lend", "repay", "repay"];
const STEP_MS = 2200;
const PAUSE_AFTER_TAP_MS = 7000;

export default function HeroDemo({ t, lang }: { t: Dict["hero"]["demo"]; lang: Lang }) {
  const [s, setS] = useState(START);
  const [feed, setFeed] = useState<Activity[]>([]);
  const [notif, setNotif] = useState(false);
  const idRef = useRef(0);
  const sRef = useRef(START);
  const [pressed, setPressed] = useState<Action | null>(null);
  const pausedUntil = useRef(0);
  const n = (x: number | string) => (lang === "bn" ? bnDigits(x) : String(x));

  sRef.current = s;
  const receive = s.lent - s.back;
  const pay = s.borrowed - s.paid;
  const net = receive - pay;
  // Same as the app: share of everything (lent and borrowed) that has been repaid.
  const progress = s.lent + s.borrowed === 0 ? 0 : (s.back + s.paid) / (s.lent + s.borrowed);

  // The notification slides in after a moment, then comes back every few seconds.
  useEffect(() => {
    const first = setTimeout(() => setNotif(true), 1800);
    const loop = setInterval(() => setNotif((v) => !v), 5200);
    return () => { clearTimeout(first); clearInterval(loop); };
  }, []);

  const push = (kind: Activity["kind"], amount: number) => {
    const who = t.people[idRef.current % t.people.length];
    idRef.current += 1;
    setFeed((f) => [{ id: idRef.current, kind, who, amount }, ...f].slice(0, 1));
  };
  const run = (a: Action) => {
    const cur = sRef.current;
    if (a === "lend") { setS((v) => ({ ...v, lent: v.lent + 5000 })); push("lent", 5000); }
    if (a === "borrow") { setS((v) => ({ ...v, borrowed: v.borrowed + 3000 })); push("borrowed", 3000); }
    if (a === "repay") {
      const amount = Math.min(2000, cur.lent - cur.back);
      if (amount <= 0) return;
      setS((v) => ({ ...v, back: v.back + amount }));
      push("repaid", amount);
    }
  };
  // A tap by the visitor pauses the loop so their own numbers stay on screen for a while.
  const tap = (a: Action) => { pausedUntil.current = Date.now() + PAUSE_AFTER_TAP_MS; run(a); };

  // Endless demo loop: "press" the next button, and after the last step go back to the starting numbers.
  useEffect(() => {
    if (matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    let step = 0;
    let release: ReturnType<typeof setTimeout> | undefined;
    const id = setInterval(() => {
      if (document.hidden || Date.now() < pausedUntil.current) return;
      if (step === SCRIPT.length) {
        step = 0;
        setS(START);
        setFeed([]);
        return;
      }
      const a = SCRIPT[step++];
      setPressed(a);
      release = setTimeout(() => setPressed(null), 380);
      run(a);
    }, STEP_MS);
    return () => { clearInterval(id); clearTimeout(release); };
  }, []);

  // Gentle 3D tilt that follows the pointer.
  const mx = useMotionValue(0);
  const my = useMotionValue(0);
  const rx = useSpring(useTransform(my, [-0.5, 0.5], [7, -7]), { stiffness: 120, damping: 18 });
  const ry = useSpring(useTransform(mx, [-0.5, 0.5], [-9, 9]), { stiffness: 120, damping: 18 });
  const onMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (e.pointerType !== "mouse") return;
    const r = e.currentTarget.getBoundingClientRect();
    mx.set((e.clientX - r.left) / r.width - 0.5);
    my.set((e.clientY - r.top) / r.height - 0.5);
  };

  const R = 74, C = 2 * Math.PI * R, ARC = 0.75; // 270° gauge
  const color = net >= 0 ? "var(--color-emerald)" : "var(--color-amber)";

  return (
    <MotionConfig reducedMotion="user">
      <div className="relative mx-auto w-full max-w-[420px]" onPointerMove={onMove} onPointerLeave={() => { mx.set(0); my.set(0); }} style={{ perspective: 1200 }}>
        {/* soft glow */}
        <div aria-hidden className="absolute inset-x-6 top-16 bottom-24 -z-10 rounded-[60px] bg-[radial-gradient(closest-side,#16a57755,transparent)] blur-2xl" />

        <motion.div
          style={{ rotateX: rx, rotateY: ry, transformStyle: "preserve-3d" }}
          initial={{ opacity: 0, y: 40, rotate: -2 }}
          animate={{ opacity: 1, y: 0, rotate: 0 }}
          transition={{ duration: 1.1, ease: [0.16, 1, 0.3, 1], delay: 0.15 }}
          className="relative mx-auto w-[300px] rounded-[46px] bg-[#0f1a15] p-[10px] shadow-[0_40px_80px_-30px_rgba(6,61,46,.55),0_0_0_1px_rgba(255,255,255,.06)_inset]"
        >
          <div className="relative h-[610px] overflow-hidden rounded-[37px] bg-white" role="img" aria-label={`${net >= 0 ? t.getBack : t.pay} ${taka(Math.abs(net), lang)}`}>
            {/* status bar */}
            <div className="flex h-8 items-center justify-between bg-mint/70 px-6 text-[11px] font-semibold text-ink-2">
              <span className="num">{n("9:41")}</span>
              <span className="mx-auto h-[18px] w-[76px] rounded-full bg-[#0f1a15]" />
              <span className="flex gap-1"><i className="h-2.5 w-3.5 rounded-[2px] border border-ink-2/70" /></span>
            </div>
            {/* hero area */}
            <div className="bg-gradient-to-b from-mint/70 to-[#f3faf6] px-4 pb-4 pt-2">
              <div className="flex items-center justify-between">
                <span className="font-display text-[13px] font-bold">{lang === "bn" ? "ধারের হিসাব" : "Dharer Hisab"}</span>
                <span className="flex rounded-full bg-white p-0.5 text-[9px] font-bold shadow-sm">
                  <span className={`rounded-full px-2 py-0.5 ${lang === "en" ? "bg-emerald text-white" : "text-muted"}`}>EN</span>
                  <span className={`rounded-full px-2 py-0.5 ${lang === "bn" ? "bg-emerald text-white" : "text-muted"}`}>বাংলা</span>
                </span>
              </div>
              <div className="relative mx-auto mt-1 grid size-[176px] place-items-center">
                <svg viewBox="0 0 176 176" className="absolute inset-0 rotate-[135deg]">
                  <circle cx="88" cy="88" r={R} fill="none" stroke="#d7eee2" strokeWidth="9" strokeLinecap="round" strokeDasharray={`${C * ARC} ${C}`} />
                  <motion.circle
                    cx="88" cy="88" r={R} fill="none" strokeWidth="9" strokeLinecap="round"
                    animate={{ strokeDasharray: `${C * ARC * progress} ${C}`, stroke: color }}
                    transition={{ duration: 0.9, ease: [0.16, 1, 0.3, 1] }}
                  />
                </svg>
                <div className="text-center">
                  <AnimatePresence mode="wait">
                    <motion.p key={net >= 0 ? "g" : "p"} initial={{ opacity: 0, y: 4 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -4 }} className="text-[11px] text-muted">
                      {net === 0 ? t.even : net > 0 ? t.getBack : t.pay}
                    </motion.p>
                  </AnimatePresence>
                  <Taka value={Math.abs(net)} lang={lang} className="block font-display text-[30px] font-extrabold leading-tight tracking-tight" />
                  <p className="text-[10px] text-muted"><span className="num">{n(Math.round(progress * 100))}%</span> {t.repaid}</p>
                </div>
              </div>
            </div>
            {/* balance rows */}
            <div className="space-y-3 px-4 pt-3">
              {[
                { label: t.receive, value: receive, base: s.lent, done: s.back, icon: ArrowDownLeft, tone: "emerald" },
                { label: t.payRow, value: pay, base: s.borrowed, done: s.paid, icon: ArrowUpRight, tone: "amber" },
              ].map((row) => (
                <div key={row.label}>
                  <div className="flex items-center gap-2.5">
                    <span className={`grid size-8 place-items-center rounded-full ${row.tone === "emerald" ? "bg-mint text-emerald" : "bg-amber-soft text-amber"}`}><row.icon size={15} strokeWidth={2.4} /></span>
                    <span className="text-[12.5px] font-semibold">{row.label}</span>
                    <Taka value={row.value} lang={lang} className={`ml-auto font-display text-[15px] font-bold ${row.tone === "emerald" ? "text-emerald" : "text-amber"}`} />
                  </div>
                  <div className={`mt-2 h-1.5 overflow-hidden rounded-full ${row.tone === "emerald" ? "bg-mint" : "bg-amber-soft"}`}>
                    <motion.div className={`h-full rounded-full ${row.tone === "emerald" ? "bg-emerald" : "bg-sun"}`} animate={{ width: `${row.base ? (row.done / row.base) * 100 : 0}%` }} transition={{ duration: 0.9, ease: [0.16, 1, 0.3, 1] }} />
                  </div>
                </div>
              ))}
            </div>
            {/* feed */}
            <div className="mt-4 border-t-8 border-[#f2f4f3] px-4 pt-3">
              <AnimatePresence initial={false}>
                {feed.length > 0 && (
                  <motion.p key="recent" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} className="text-[12px] font-bold">{t.recent}</motion.p>
                )}
              </AnimatePresence>
              <ul className="mb-1">
                <AnimatePresence initial={false}>
                  {feed.map((a) => (
                    <motion.li key={a.id} layout initial={{ opacity: 0, x: -16, height: 0 }} animate={{ opacity: 1, x: 0, height: "auto" }} exit={{ opacity: 0, height: 0 }} transition={{ duration: 0.45, ease: [0.16, 1, 0.3, 1] }} className="overflow-hidden">
                      <div className="flex items-center gap-2.5 border-b border-[#eef0ef] py-2">
                        <span className={`grid size-7 place-items-center rounded-full ${a.kind === "borrowed" ? "bg-amber-soft text-amber" : "bg-mint text-emerald"}`}>
                          {a.kind === "repaid" ? <HandCoins size={13} /> : a.kind === "lent" ? <ArrowUpRight size={13} /> : <ArrowDownLeft size={13} />}
                        </span>
                        <span className="truncate text-[11.5px] font-medium">{a.who}</span>
                        <span className={`num ml-auto text-[11.5px] font-bold ${a.kind === "borrowed" ? "text-amber" : "text-emerald"}`}>{a.kind === "repaid" ? "+" : ""}{taka(a.amount, lang)}</span>
                      </div>
                    </motion.li>
                  ))}
                </AnimatePresence>
              </ul>
              <p className="text-[12px] font-bold">{t.dueSoon}</p>
              <ul className="mt-1">
                {[{ who: t.people[1], amt: 3000, when: t.late, late: true }, { who: t.people[0], amt: 5000, when: t.daysLeft, late: false }].map((d) => (
                  <li key={d.who} className="flex items-center gap-2.5 border-b border-[#eef0ef] py-2 last:border-0">
                    <span className="grid size-7 place-items-center rounded-full bg-mint text-[11px] font-bold text-emerald-deep">{d.who.slice(0, 1)}</span>
                    <span className="min-w-0">
                      <span className="block truncate text-[11.5px] font-medium">{fill(t.owes, d.who, lang, taka(d.amt, lang))}</span>
                      <span className={`block text-[10px] ${d.late ? "font-semibold text-ruby" : "text-muted"}`}>{d.when}</span>
                    </span>
                    <span className="ml-auto rounded-md border border-line px-2 py-1 text-[10px] font-semibold text-emerald">{t.remind}</span>
                  </li>
                ))}
              </ul>
            </div>
            {/* bottom bar */}
            <div className="absolute inset-x-0 bottom-0 flex h-14 items-center justify-around border-t border-[#eef0ef] bg-white px-3">
              {[0, 1].map((i) => <span key={i} className={`h-1.5 w-8 rounded-full ${i === 0 ? "bg-emerald/70" : "bg-line"}`} />)}
              <span className="-mt-5 grid size-11 place-items-center rounded-full bg-emerald text-xl text-white shadow-lg shadow-emerald/30">+</span>
              {[2, 3].map((i) => <span key={i} className="h-1.5 w-8 rounded-full bg-line" />)}
            </div>
          </div>
        </motion.div>

        {/* floating notification */}
        <AnimatePresence>
          {notif && (
            <motion.div
              initial={{ opacity: 0, y: -18, scale: 0.94 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: -12, scale: 0.96 }}
              transition={{ type: "spring", stiffness: 260, damping: 22 }}
              className="absolute -right-3 top-2 w-[240px] sm:-right-20 rounded-2xl border border-white/60 bg-white/85 p-3 shadow-[0_18px_40px_-18px_rgba(16,35,27,.45)] backdrop-blur-md sm:-right-10"
              aria-hidden
            >
              <div className="flex items-start gap-2.5">
                <span className="grid size-8 shrink-0 place-items-center rounded-lg bg-emerald text-white"><BellRing size={15} /></span>
                <div>
                  <p className="text-[12.5px] font-bold leading-snug">{t.notifTitle}</p>
                  <p className="mt-0.5 text-[11px] leading-snug text-muted">{t.notifBody}</p>
                </div>
              </div>
            </motion.div>
          )}
        </AnimatePresence>

        {/* controls */}
        <div className="relative z-10 mt-6">
          <p className="mb-3 text-center text-sm text-muted">{t.hint}</p>
          <div className="flex flex-wrap justify-center gap-2">
            <DemoButton onClick={() => tap("lend")} pressed={pressed === "lend"} tone="emerald" icon={<ArrowUpRight size={16} />} label={t.lend} sub={`+${taka(5000, lang)}`} />
            <DemoButton onClick={() => tap("borrow")} pressed={pressed === "borrow"} tone="amber" icon={<ArrowDownLeft size={16} />} label={t.borrow} sub={`+${taka(3000, lang)}`} />
            <DemoButton onClick={() => tap("repay")} pressed={pressed === "repay"} tone="ink" icon={<HandCoins size={16} />} label={t.repay} sub={taka(2000, lang)} />
          </div>
          <p className="sr-only" aria-live="polite">{`${t.receive} ${taka(receive, lang)}. ${t.payRow} ${taka(pay, lang)}.`}</p>
        </div>
      </div>
    </MotionConfig>
  );
}

function DemoButton({ onClick, tone, icon, label, sub, pressed }: { onClick: () => void; tone: "emerald" | "amber" | "ink"; icon: React.ReactNode; label: string; sub: string; pressed: boolean }) {
  const tones = {
    emerald: "bg-emerald text-white hover:bg-emerald-2",
    amber: "bg-amber text-white hover:brightness-110",
    ink: "bg-ink text-paper hover:bg-ink-2",
  };
  return (
    <motion.button type="button" onClick={onClick} whileTap={{ scale: 0.94 }} whileHover={{ y: -2 }}
      animate={pressed ? { scale: 0.93, y: 1 } : { scale: 1, y: 0 }} transition={{ type: "spring", stiffness: 500, damping: 22 }}
      className={`flex h-12 items-center gap-2 rounded-2xl px-4 text-left shadow-sm transition-[filter,box-shadow] ${pressed ? "ring-4 ring-sun/50 brightness-110" : ""} ${tones[tone]}`}>
      {icon}
      <span className="leading-tight">
        <span className="block text-[13.5px] font-semibold">{label}</span>
        <span className="num block text-[11px] opacity-80">{sub}</span>
      </span>
    </motion.button>
  );
}
