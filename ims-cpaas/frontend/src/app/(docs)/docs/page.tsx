'use client';

import { useState } from 'react';
import { BookOpen, MessageSquare, Phone, Globe, Key, Webhook, Code, ChevronRight, Search } from 'lucide-react';
import Link from 'next/link';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { ROUTES } from '@/lib/constants';

const sections = [
  { icon: MessageSquare, title: 'SMS API', description: 'Send and receive SMS messages', href: ROUTES.DOCS_API_REFERENCE, color: 'bg-blue-500' },
  { icon: Phone, title: 'Voice API', description: 'Make and receive voice calls', href: ROUTES.DOCS_API_REFERENCE, color: 'bg-green-500' },
  { icon: Globe, title: 'Phone Numbers', description: 'Provision and manage numbers', href: ROUTES.DOCS_API_REFERENCE, color: 'bg-purple-500' },
  { icon: Key, title: 'Authentication', description: 'API keys and security', href: ROUTES.DOCS_API_REFERENCE, color: 'bg-amber-500' },
  { icon: Webhook, title: 'Webhooks', description: 'Real-time event notifications', href: ROUTES.DOCS_API_REFERENCE, color: 'bg-cyan-500' },
  { icon: Code, title: 'SDKs & Libraries', description: 'Client libraries and tools', href: ROUTES.DOCS_API_REFERENCE, color: 'bg-indigo-500' },
];

const quickLinks = [
  { title: 'Send your first SMS', desc: 'Learn how to send an SMS in 5 minutes' },
  { title: 'Purchase a phone number', desc: 'Find and buy available numbers' },
  { title: 'Create an IVR flow', desc: 'Build interactive voice responses' },
  { title: 'Manage webhooks', desc: 'Configure event callbacks' },
];

export default function DocsPage() {
  const [search, setSearch] = useState('');

  return (
    <div className="min-h-screen bg-muted/30">
      <div className="border-b bg-background">
        <div className="container py-12">
          <div className="mx-auto max-w-3xl text-center">
            <Badge variant="secondary" className="mb-4">Documentation</Badge>
            <h1 className="text-4xl font-bold tracking-tight">API Documentation</h1>
            <p className="mt-3 text-lg text-muted-foreground">Everything you need to build with IMS Cloud CPaaS</p>
            <div className="relative mt-8 max-w-xl mx-auto">
              <Search className="absolute left-4 top-1/2 h-5 w-5 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search documentation..." className="pl-12 h-12 text-base" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
          </div>
        </div>
      </div>

      <div className="container py-12">
        <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
          {sections.map((section) => (
            <Link key={section.title} href={section.href}>
              <Card className="h-full transition-all hover:shadow-md hover:-translate-y-1">
                <CardHeader>
                  <div className={`flex h-12 w-12 items-center justify-center rounded-lg ${section.color} text-white mb-2`}>
                    <section.icon className="h-6 w-6" />
                  </div>
                  <CardTitle>{section.title}</CardTitle>
                  <CardDescription>{section.description}</CardDescription>
                </CardHeader>
              </Card>
            </Link>
          ))}
        </div>

        <div className="mt-12">
          <h2 className="text-2xl font-bold mb-6">Quick Start Guides</h2>
          <div className="grid gap-4 md:grid-cols-2">
            {quickLinks.map((link) => (
              <Link key={link.title} href={ROUTES.DOCS_API_REFERENCE}>
                <Card className="transition-all hover:bg-accent">
                  <CardContent className="flex items-center justify-between p-4">
                    <div>
                      <p className="font-medium">{link.title}</p>
                      <p className="text-sm text-muted-foreground">{link.desc}</p>
                    </div>
                    <ChevronRight className="h-5 w-5 text-muted-foreground" />
                  </CardContent>
                </Card>
              </Link>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
