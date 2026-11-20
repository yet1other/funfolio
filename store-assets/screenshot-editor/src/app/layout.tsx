import type { Metadata } from "next";
import { Inter, Source_Serif_4 } from "next/font/google";
import "./globals.css";

// Editor chrome.
const font = Inter({ subsets: ["latin"] });

// Marketing type, matching the approved 2.5.0 design canvas: Source Serif 4 at
// a regular weight for headlines and Inter for labels. Loading them here makes
// local and CI (Linux) renders identical; scripts these faces do not cover
// (Georgian, Armenian, Arabic, Hebrew, Indic, Thai, CJK) use system faces.
const marketingSerif = Source_Serif_4({
  subsets: ["latin", "latin-ext", "cyrillic", "cyrillic-ext", "greek", "vietnamese"],
  weight: ["400"],
  variable: "--font-marketing-serif",
});
const marketingSans = Inter({
  subsets: ["latin", "latin-ext", "cyrillic", "cyrillic-ext", "greek", "vietnamese"],
  weight: ["500"],
  variable: "--font-marketing-sans",
});

export const metadata: Metadata = {
  title: "App Store Screenshots",
  description: "Design and export App Store + Google Play screenshots.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={`${marketingSerif.variable} ${marketingSans.variable}`}>
      <body className={font.className}>{children}</body>
    </html>
  );
}
