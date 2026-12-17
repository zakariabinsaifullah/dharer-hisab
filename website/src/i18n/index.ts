import en from "./en";
import bn from "./bn";
import type { Lang } from "../lib/site";

export const dicts = { en, bn };
export const getDict = (lang: Lang) => dicts[lang];
export type { Dict, DocBlock } from "./en";
