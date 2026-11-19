import fs from "node:fs";
import path from "node:path";
import process from "node:process";
import { COPY, LOCALES } from "./marketing-copy.mjs";
import { buildCreativeDecks, buildDuoDecks } from "./duo-decks.mjs";

// One-shot updater: adds the iPhone Duo and App Store creative decks to the
// existing project JSON without touching the shipped iPhone/iPad/Android decks.
const file = path.join(process.cwd(), "app-store-screenshots.json");
const state = JSON.parse(fs.readFileSync(file, "utf8"));

Object.assign(state.slidesByDevice, buildDuoDecks());
Object.assign(
  state.slidesByDevice,
  buildCreativeDecks(
    Object.fromEntries(
      LOCALES.map((locale) => [locale, COPY[locale].headlines[0].replace("\n", " ")]),
    ),
  ),
);

fs.writeFileSync(file, `${JSON.stringify(state, null, 2)}\n`);
console.log("Added duo + creative decks to app-store-screenshots.json");
