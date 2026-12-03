import fs from "node:fs";
import path from "node:path";
import process from "node:process";

const editorRoot = process.cwd();
const repositoryRoot = path.resolve(editorRoot, "../..");
const project = JSON.parse(
  fs.readFileSync(path.join(editorRoot, "app-store-screenshots.json"), "utf8"),
);

const applicationLocales = [
  "ar", "az", "be", "bn", "da", "de", "el", "en", "es", "fi",
  "fr", "he", "hi", "hu", "hy", "id", "it", "ja", "ka", "kk",
  "ko", "ky", "nb", "nl", "pl", "pt", "ro", "ru", "sv", "tg",
  "th", "tk", "tr", "uk", "uz", "vi", "zh",
];
const unsupportedByBothStores = ["tg", "tk", "uz"];
const expectedLocales = applicationLocales.filter(
  (locale) => !unsupportedByBothStores.includes(locale),
);

const resourceRoots = [
  "composeApp/src/commonMain/moko-resources",
  "game/blockblast/src/commonMain/moko-resources",
  "game/twentyfortyeight/src/commonMain/moko-resources",
  "game/fruitmerge/src/commonMain/moko-resources",
  "game/fallingblocks/src/commonMain/moko-resources",
  "game/chess/src/commonMain/moko-resources",
  "game/checkers/src/commonMain/moko-resources",
  "game/backgammon/src/commonMain/moko-resources",
  "game/dominoes/src/commonMain/moko-resources",
];

function assert(condition, message) {
  if (!condition) throw new Error(message);
}

function localesAt(relativeRoot) {
  return fs
    .readdirSync(path.join(repositoryRoot, relativeRoot), { withFileTypes: true })
    .filter((entry) => entry.isDirectory() && !["images", "files"].includes(entry.name))
    .map((entry) => (entry.name === "base" ? "en" : entry.name))
    .sort();
}

for (const root of resourceRoots) {
  assert(
    JSON.stringify(localesAt(root)) === JSON.stringify(applicationLocales),
    `${root} locale set differs from the application localization contract`,
  );
}

assert(
  JSON.stringify(project.locales) === JSON.stringify(expectedLocales),
  `project locales must match all ${expectedLocales.length} store-supported application locales`,
);
assert(project.locale === "en", "English must remain the editor default");

for (const device of ["iphone", "ipad", "android"]) {
  const slides = project.slidesByDevice[device];
  assert(Array.isArray(slides) && slides.length === 7, `${device} must contain seven slides`);
  for (const [index, slide] of slides.entries()) {
    for (const locale of expectedLocales) {
      assert(
        typeof slide.label?.[locale] === "string" && slide.label[locale].trim().length > 0,
        `${device} slide ${index + 1} is missing label.${locale}`,
      );
      assert(
        typeof slide.headline?.[locale] === "string" && slide.headline[locale].trim().length > 0,
        `${device} slide ${index + 1} is missing headline.${locale}`,
      );
    }
  }
}

const featureSlides = project.slidesByDevice["feature-graphic"];
assert(Array.isArray(featureSlides) && featureSlides.length === 1, "feature graphic must contain one slide");
for (const locale of expectedLocales) {
  assert(
    typeof featureSlides[0].headline?.[locale] === "string" &&
      featureSlides[0].headline[locale].trim().length > 0,
    `feature graphic is missing headline.${locale}`,
  );
}

for (const [device, count] of [["duo-outer", 3], ["duo-inner-landscape", 3], ["android-fold", 3], ["android-fold-outer", 3], ["android-fold-square", 2]]) {
  const slides = project.slidesByDevice[device];
  assert(Array.isArray(slides) && slides.length === count, `${device} must contain ${count} slides`);
  for (const [index, slide] of slides.entries()) {
    for (const locale of expectedLocales) {
      assert(
        typeof slide.label?.[locale] === "string" && slide.label[locale].trim().length > 0,
        `${device} slide ${index + 1} is missing label.${locale}`,
      );
      assert(
        typeof slide.headline?.[locale] === "string" && slide.headline[locale].trim().length > 0,
        `${device} slide ${index + 1} is missing headline.${locale}`,
      );
    }
  }
}

for (const device of ["store-header", "store-universal", "store-search"]) {
  const slides = project.slidesByDevice[device];
  assert(Array.isArray(slides) && slides.length === 1, `${device} must contain one slide`);
  for (const locale of expectedLocales) {
    assert(
      typeof slides[0].label?.[locale] === "string" && slides[0].label[locale].trim().length > 0,
      `${device} is missing label.${locale}`,
    );
    assert(
      typeof slides[0].headline?.[locale] === "string" && slides[0].headline[locale].trim().length > 0,
      `${device} is missing headline.${locale}`,
    );
  }
}

console.log(
  `Verified complete screenshot copy for ${expectedLocales.length} store-supported locales; ` +
    `${unsupportedByBothStores.join(", ")} remain app-only.`,
);
