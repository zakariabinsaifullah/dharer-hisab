import { useEffect, useRef, useState } from "react";
import { MotionConfig, motion } from "motion/react";
import { ChevronLeft, ChevronRight } from "lucide-react";

type Item = { src: string; caption: string };

// Left edge of the page content, so the first screenshot lines up with the section heading.
const EDGE = "max(1.25rem, calc((100vw - 80rem) / 2 + 2rem))";

/**
 * Real app screenshots in phone frames, on the browser's own horizontal scrolling with snap points:
 * swipe on touch, trackpad or Shift+wheel, drag with a mouse, or use the arrow buttons.
 */
export default function Screens({ items, label, prevLabel, nextLabel }: { items: Item[]; label: string; prevLabel: string; nextLabel: string }) {
  const scroller = useRef<HTMLDivElement>(null);
  const [atStart, setAtStart] = useState(true);
  const [atEnd, setAtEnd] = useState(false);
  const drag = useRef<{ x: number; left: number; moved: boolean } | null>(null);

  useEffect(() => {
    const el = scroller.current;
    if (!el) return;
    const update = () => {
      setAtStart(el.scrollLeft <= 4);
      setAtEnd(el.scrollLeft + el.clientWidth >= el.scrollWidth - 4);
    };
    update();
    el.addEventListener("scroll", update, { passive: true });
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => { el.removeEventListener("scroll", update); ro.disconnect(); };
  }, []);

  const step = (dir: 1 | -1) => {
    const el = scroller.current;
    if (!el) return;
    const card = el.querySelector("figure");
    const width = card ? card.getBoundingClientRect().width + 24 : 300; // card + gap
    const perClick = el.clientWidth > 1000 ? 2 : 1;
    const reduce = matchMedia("(prefers-reduced-motion: reduce)").matches;
    el.scrollBy({ left: dir * width * perClick, behavior: reduce ? "auto" : "smooth" });
  };

  // Mouse drag (touch and trackpads already scroll natively).
  const onPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (e.pointerType !== "mouse" || !scroller.current) return;
    drag.current = { x: e.clientX, left: scroller.current.scrollLeft, moved: false };
    scroller.current.style.scrollSnapType = "none";
  };
  const onPointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    const d = drag.current;
    const el = scroller.current;
    if (!d || !el) return;
    const dx = e.clientX - d.x;
    if (Math.abs(dx) > 4) d.moved = true;
    el.scrollLeft = d.left - dx;
  };
  const endDrag = () => {
    const el = scroller.current;
    if (!drag.current || !el) return;
    drag.current = null;
    // Let the browser snap to the nearest screenshot again.
    el.style.scrollSnapType = "";
  };

  return (
    <MotionConfig reducedMotion="user">
      <div className="relative">
        <div
          ref={scroller}
          role="region"
          aria-roledescription="carousel"
          aria-label={label}
          tabIndex={0}
          onPointerDown={onPointerDown}
          onPointerMove={onPointerMove}
          onPointerUp={endDrag}
          onPointerLeave={endDrag}
          onClickCapture={(e) => { if (drag.current?.moved) e.preventDefault(); }}
          className="flex cursor-grab snap-x snap-mandatory gap-6 overflow-x-auto overscroll-x-contain pb-4 pr-5 outline-none select-none active:cursor-grabbing [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
          style={{ paddingLeft: EDGE, scrollPaddingLeft: EDGE }}
        >
          {items.map((it, i) => (
            <motion.figure key={it.src} className="w-[276px] shrink-0 snap-start"
              initial={{ opacity: 0, y: 40 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }}
              transition={{ delay: i * 0.06, duration: 0.8, ease: [0.16, 1, 0.3, 1] }}>
              <div className="rounded-[40px] bg-[#0f1a15] p-[9px] shadow-[0_30px_60px_-30px_rgba(6,61,46,.5)] transition-transform duration-500 hover:-translate-y-2">
                <img src={`/screens/${it.src}.webp`} alt={it.caption} width={540} height={1200} loading="lazy" decoding="async" draggable={false}
                  className="pointer-events-none aspect-[9/20] w-full rounded-[32px] bg-white object-cover object-top" />
              </div>
              <figcaption className="mt-4 px-2 text-center text-[14.5px] leading-snug text-muted">{it.caption}</figcaption>
            </motion.figure>
          ))}
          {/* keeps the last screenshot clear of the right edge */}
          <div aria-hidden className="w-px shrink-0" />
        </div>
        <div className="mx-auto mt-6 flex max-w-7xl items-center justify-end gap-2 px-5 sm:px-8">
          <button type="button" onClick={() => step(-1)} disabled={atStart} aria-label={prevLabel}
            className="grid size-12 place-items-center rounded-full border border-line bg-white transition hover:border-emerald hover:text-emerald active:scale-95 disabled:opacity-35 disabled:hover:border-line disabled:hover:text-current">
            <ChevronLeft size={20} />
          </button>
          <button type="button" onClick={() => step(1)} disabled={atEnd} aria-label={nextLabel}
            className="grid size-12 place-items-center rounded-full border border-line bg-white transition hover:border-emerald hover:text-emerald active:scale-95 disabled:opacity-35 disabled:hover:border-line disabled:hover:text-current">
            <ChevronRight size={20} />
          </button>
        </div>
      </div>
    </MotionConfig>
  );
}
