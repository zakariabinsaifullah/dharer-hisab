import { useEffect } from "react";
import { animate, motion, useMotionValue, useTransform } from "motion/react";
import { taka, type Lang } from "../../lib/site";

/** A taka amount that counts smoothly to its new value. */
export function Taka({ value, lang, className }: { value: number; lang: Lang; className?: string }) {
  const mv = useMotionValue(value);
  const text = useTransform(mv, (v) => taka(v, lang));
  useEffect(() => {
    const c = animate(mv, value, { duration: 0.9, ease: [0.16, 1, 0.3, 1] });
    return c.stop;
  }, [value, mv]);
  return <motion.span className={`num ${className ?? ""}`}>{text}</motion.span>;
}

export const fadeUp = {
  initial: { opacity: 0, y: 24 },
  whileInView: { opacity: 1, y: 0 },
  viewport: { once: true, margin: "-10% 0px" },
  transition: { duration: 0.8, ease: [0.16, 1, 0.3, 1] },
} as const;
