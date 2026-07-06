import type { Metadata } from 'next';
import { Inter } from 'next/font/google';
import { Providers } from '@/providers/Providers';
import './globals.css';

const inter = Inter({ subsets: ['latin'], variable: '--font-inter' });

export const metadata: Metadata = {
  title: {
    default: 'IMS Cloud CPaaS - Developer Portal',
    template: '%s | IMS Cloud CPaaS',
  },
  description: 'Cloud Communications Platform as a Service - Build voice, SMS, and messaging applications',
  keywords: ['CPaaS', 'SMS', 'Voice', 'API', 'Communications', 'Cloud'],
  authors: [{ name: 'IMS Cloud' }],
  openGraph: {
    title: 'IMS Cloud CPaaS',
    description: 'Enterprise-grade communications platform',
    type: 'website',
  },
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" suppressHydrationWarning>
      <body className={`${inter.variable} font-sans antialiased`}>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
