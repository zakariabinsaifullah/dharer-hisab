// One place for facts that appear on many pages.
export const SITE = {
  url: "https://dharer-hisab.devzakaria.com",
  email: "zbinsaifullah@gmail.com",
  // Set this once the app is live on Google Play; until then the site asks people to join the test.
  playUrl: null as string | null,
  // Closed test on Google Play: only people on the tester list can open these.
  testWebUrl: "https://play.google.com/apps/testing/com.devzakaria.dharerhisab",
  testStoreUrl: "https://play.google.com/store/apps/details?id=com.devzakaria.dharerhisab",
  packageName: "com.devzakaria.dharerhisab",
  minAndroid: "8.0",
  policyUpdated: "2026-12-17",
};

export type Lang = "en" | "bn";

const BN_DIGITS = "০১২৩৪৫৬৭৮৯";
export const bnDigits = (s: string | number) => String(s).replace(/\d/g, (d) => BN_DIGITS[Number(d)]);

/** Groups taka the South Asian way (1,00,000) and prefixes ৳. */
export function taka(n: number, lang: Lang = "en"): string {
  const neg = n < 0;
  const s = Math.round(Math.abs(n)).toString();
  const last3 = s.slice(-3);
  const rest = s.slice(0, -3).replace(/\B(?=(\d{2})+(?!\d))/g, ",");
  const grouped = rest ? `${rest},${last3}` : last3;
  const out = `${neg ? "−" : ""}৳${grouped}`;
  return lang === "bn" ? bnDigits(out) : out;
}

export const mailto = (subject: string, body = "") =>
  `mailto:${SITE.email}?subject=${encodeURIComponent(subject)}${body ? `&body=${encodeURIComponent(body)}` : ""}`;

/** Path of the same page in the other language. */
export function localePath(lang: Lang, path: string): string {
  const clean = path.replace(/^\/bn(?=\/|$)/, "") || "/";
  return lang === "bn" ? (clean === "/" ? "/bn/" : `/bn${clean}`) : clean;
}

/** Bangla possessive: রহিম → রহিমের, তানিয়া → তানিয়ার. */
export function possessive(name: string, lang: Lang): string {
  if (lang !== "bn") return name;
  return /[\u09BE-\u09CC]$/.test(name) ? `${name}র` : `${name}ের`;
}

/** Fills {who}, {pos} and {amt} in a sentence template. */
export const fill = (tpl: string, who: string, lang: Lang, amt = "") =>
  tpl.replace("{who}", who).replace("{pos}", possessive(who, lang)).replace("{amt}", amt);
