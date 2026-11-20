import type { Metadata } from "next";
import { Inter, Noto_Sans, Noto_Serif } from "next/font/google";
import "./globals.css";

// Editor chrome.
const font = Inter({ subsets: ["latin"] });

// Marketing type for the Pressed Paper store art: the app's platform serif and
// sans on Android (Noto). Loading them here makes local and CI (Linux) renders
// identical; scripts without Noto coverage fall back to the system faces.
const marketingSerif = Noto_Serif({
  subsets: ["latin", "latin-ext", "cyrillic", "cyrillic-ext", "greek", "vietnamese"],
  weight: ["500"],
  variable: "--font-marketing-serif",
});
const marketingSans = Noto_Sans({
  subsets: ["latin", "latin-ext", "cyrillic", "cyrillic-ext", "greek", "vietnamese"],
  weight: ["500", "600"],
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
