import { useEffect, useRef, useState } from "react";
import { MotionConfig, animate, motion, useMotionValue } from "motion/react";
import { ChevronLeft, ChevronRight } from "lucide-react";

type Item = { src: string; caption: string };

/** Real app screenshots in phone frames. Drag, swipe, or use the arrow buttons and keys. */
export default function Screens({ items, prevLabel, nextLabel }: { items: Item[]; prevLabel: string; nextLabel: string }) {
  const track = useRef<HTMLDivElement>(null);
  const viewport = useRef<HTMLDivElement>(null);
  const x = useMotionValue(0);
  const [bounds, setBounds] = useState({ left: 0, right: 0 });
  const [index, setIndex] = useState(0);
  const STEP = 300; // card width + gap
  // The last position where the track still moves; past it the end of the track is already visible.
  const maxIndex = Math.min(items.length - 1, Math.ceil(-bounds.left / STEP));

  useEffect(() => {
    const measure = () => {
      if (!track.current || !viewport.current) return;
      const overflow = track.current.scrollWidth - viewport.current.clientWidth;
      setBounds({ left: -Math.max(0, overflow), right: 0 });
    };
    measure();
    const ro = new ResizeObserver(measure);
    if (viewport.current) ro.observe(viewport.current);
    return () => ro.disconnect();
  }, []);

  const go = (i: number) => {
    const next = Math.max(0, Math.min(maxIndex, i));
    setIndex(next);
    animate(x, Math.max(bounds.left, -next * STEP), { type: "spring", stiffness: 220, damping: 30 });
  };

  return (
    <MotionConfig reducedMotion="user">
      <div className="relative">
        <div ref={viewport} className="overflow-hidden pr-5" style={{ paddingLeft: "max(1.25rem, calc((100vw - 80rem) / 2 + 2rem))" }} onKeyDown={(e) => { if (e.key === "ArrowRight") go(index + 1); if (e.key === "ArrowLeft") go(index - 1); }}>
          <motion.div
            ref={track} drag="x" dragConstraints={bounds} dragElastic={0.08} style={{ x }}
            onDragEnd={() => setIndex(Math.min(maxIndex, Math.round(-x.get() / STEP)))}
            className="flex w-max cursor-grab gap-6 pb-4 active:cursor-grabbing"
          >
            {items.map((it, i) => (
              <motion.figure key={it.src} className="w-[276px] shrink-0 select-none"
                initial={{ opacity: 0, y: 40 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }}
                transition={{ delay: i * 0.06, duration: 0.8, ease: [0.16, 1, 0.3, 1] }}>
                <div className="rounded-[40px] bg-[#0f1a15] p-[9px] shadow-[0_30px_60px_-30px_rgba(6,61,46,.5)] transition-transform duration-500 hover:-translate-y-2">
                  <img src={`/screens/${it.src}.webp`} alt={it.caption} width={540} height={1200} loading="lazy" decoding="async" draggable={false}
                    className="pointer-events-none aspect-[9/20] w-full rounded-[32px] bg-white object-cover object-top" />
                </div>
                <figcaption className="mt-4 px-2 text-center text-[14.5px] leading-snug text-muted">{it.caption}</figcaption>
              </motion.figure>
            ))}
          </motion.div>
        </div>
        <div className="mx-auto mt-6 flex max-w-7xl items-center justify-end gap-2 px-5 sm:px-8">
          <button type="button" onClick={() => go(index - 1)} disabled={index === 0} aria-label={prevLabel}
            className="grid size-12 place-items-center rounded-full border border-line bg-white transition hover:border-emerald hover:text-emerald disabled:opacity-35"><ChevronLeft size={20} /></button>
          <button type="button" onClick={() => go(index + 1)} disabled={index >= maxIndex} aria-label={nextLabel}
            className="grid size-12 place-items-center rounded-full border border-line bg-white transition hover:border-emerald hover:text-emerald disabled:opacity-35"><ChevronRight size={20} /></button>
        </div>
      </div>
    </MotionConfig>
  );
}
