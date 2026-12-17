// @ts-check
import { defineConfig } from "astro/config";
import react from "@astrojs/react";
import sitemap from "@astrojs/sitemap";
import tailwindcss from "@tailwindcss/vite";

export default defineConfig({
  site: "https://dharer-hisab.devzakaria.com",
  trailingSlash: "ignore",
  build: { format: "directory" },
  integrations: [
    react(),
    sitemap({
      i18n: { defaultLocale: "en", locales: { en: "en", bn: "bn-BD" } },
      filter: (page) => !page.includes("/404"),
    }),
  ],
  vite: { plugins: [tailwindcss()] },
});
