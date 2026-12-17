# Dharer Hisab website

Landing page, user guide, privacy policy and contact page for the Dharer Hisab Android app,
in English (`/`) and Bangla (`/bn/`). Live at https://dharer-hisab.devzakaria.com

Built with Astro (static pages), Tailwind CSS 4, React islands with Motion for the interactive parts,
Radix UI (FAQ accordion), Lenis (smooth scrolling) and Lucide icons. Fonts are self-hosted:
Bricolage Grotesque, Inter, Hind Siliguri, Caveat and Galada. No cookies, analytics or third-party requests.

## Commands

```bash
npm install
npm run dev       # local dev server at http://localhost:4321
npm run build     # static site in dist/
npm run deploy    # build and deploy to Cloudflare (Workers static assets, custom domain in wrangler.jsonc)
```

Astro needs Node 22.23.4 or newer; a local `node` package (v24) is a dev dependency, so `npm run` uses it.

## Where things are

- All text, both languages: `src/i18n/en.ts` and `src/i18n/bn.ts` (same shape; TypeScript enforces it).
- Email, Play Store link, policy date: `src/lib/site.ts`. Set `playUrl` when the app goes live.
- Pages: `src/views/*.astro`, routed by thin files in `src/pages/` and `src/pages/bn/`.
- App screenshots: `public/screens/*.webp` (540 px wide, from the emulator with a clean status bar).
- Security headers and caching: `public/_headers`.
