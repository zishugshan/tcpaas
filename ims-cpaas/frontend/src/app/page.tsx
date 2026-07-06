'use client';

import Link from 'next/link';
import { motion } from 'framer-motion';
import {
  MessageSquare,
  Phone,
  Globe,
  Shield,
  Zap,
  BarChart3,
  ArrowRight,
  ChevronRight,
  Star,
  Users,
  Headphones,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';

const features = [
  { icon: MessageSquare, title: 'SMS API', description: 'Send and receive SMS globally with 99.99% uptime. Two-way messaging, scheduled delivery, and real-time delivery reports.' },
  { icon: Phone, title: 'Voice API', description: 'Build voice applications with programmable SIP trunks, IVR flows, conference bridges, and call recording.' },
  { icon: Globe, title: 'Phone Numbers', description: 'Local, national, mobile, and toll-free numbers in 100+ countries with instant provisioning.' },
  { icon: Shield, title: 'Security', description: 'Enterprise-grade security with encryption at rest and in transit, API key authentication, and role-based access.' },
  { icon: Zap, title: 'Low Latency', description: 'Global edge network with sub-50ms latency. Built on redundant infrastructure with automatic failover.' },
  { icon: BarChart3, title: 'Analytics', description: 'Real-time usage analytics, cost tracking, and detailed CDR logs with customizable dashboards.' },
];

const stats = [
  { value: '99.99%', label: 'Uptime SLA' },
  { value: '100+', label: 'Countries' },
  { value: '50ms', label: 'Avg Latency' },
  { value: '10B+', label: 'Messages/Year' },
];

const pricing = [
  { name: 'Free', price: '$0', desc: 'Perfect for testing and small projects', sms: '100 SMS', voice: '60 min', numbers: '1 Number', apiKeys: '2 Keys', popular: false },
  { name: 'Starter', price: '$49', desc: 'For growing businesses', sms: '5,000 SMS', voice: '1,000 min', numbers: '5 Numbers', apiKeys: '10 Keys', popular: true },
  { name: 'Business', price: '$299', desc: 'For high-volume senders', sms: '50,000 SMS', voice: '10,000 min', numbers: '25 Numbers', apiKeys: '50 Keys', popular: false },
  { name: 'Enterprise', price: 'Custom', desc: 'For large-scale deployments', sms: 'Unlimited', voice: 'Unlimited', numbers: 'Unlimited', apiKeys: 'Unlimited', popular: false },
];

export default function LandingPage() {
  return (
    <div className="min-h-screen">
      {/* Navigation */}
      <nav className="sticky top-0 z-50 border-b bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60">
        <div className="container flex h-16 items-center justify-between">
          <div className="flex items-center gap-2 font-bold text-xl">
            <Phone className="h-6 w-6 text-primary" />
            <span>IMS Cloud</span>
          </div>
          <div className="hidden md:flex items-center gap-6">
            <Link href="#features" className="text-sm font-medium hover:text-primary">Features</Link>
            <Link href="#pricing" className="text-sm font-medium hover:text-primary">Pricing</Link>
            <Link href="/docs" className="text-sm font-medium hover:text-primary">Docs</Link>
          </div>
          <div className="flex items-center gap-3">
            <Button variant="ghost" asChild>
              <Link href="/login">Sign In</Link>
            </Button>
            <Button asChild>
              <Link href="/register">Get Started</Link>
            </Button>
          </div>
        </div>
      </nav>

      {/* Hero */}
      <section className="relative overflow-hidden border-b">
        <div className="absolute inset-0 bg-grid opacity-[0.03] dark:opacity-[0.05]" />
        <div className="container relative py-20 lg:py-32">
          <div className="mx-auto max-w-4xl text-center">
            <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.5 }}>
              <Badge variant="secondary" className="mb-4 px-4 py-1 text-sm">
                Now in Public Beta
              </Badge>
              <h1 className="text-4xl font-extrabold tracking-tight sm:text-5xl lg:text-6xl">
                Build Powerful Communications
                <span className="text-primary"> Applications</span>
              </h1>
              <p className="mt-6 text-lg text-muted-foreground max-w-2xl mx-auto">
                The enterprise-grade CPaaS platform for building voice, SMS, and messaging applications.
                Simple APIs, global reach, and carrier-grade reliability.
              </p>
              <div className="mt-8 flex flex-col sm:flex-row items-center justify-center gap-4">
                <Button size="lg" className="w-full sm:w-auto text-base" asChild>
                  <Link href="/register">
                    Start Free Trial <ArrowRight className="ml-2 h-4 w-4" />
                  </Link>
                </Button>
                <Button size="lg" variant="outline" className="w-full sm:w-auto text-base" asChild>
                  <Link href="/docs">Read Documentation</Link>
                </Button>
              </div>
            </motion.div>
          </div>
        </div>
      </section>

      {/* Stats */}
      <section className="border-b py-12">
        <div className="container">
          <div className="grid grid-cols-2 gap-8 md:grid-cols-4">
            {stats.map((stat) => (
              <div key={stat.label} className="text-center">
                <div className="text-3xl font-bold">{stat.value}</div>
                <div className="text-sm text-muted-foreground mt-1">{stat.label}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Features */}
      <section id="features" className="border-b py-20">
        <div className="container">
          <div className="text-center mb-12">
            <h2 className="text-3xl font-bold tracking-tight">Everything You Need</h2>
            <p className="mt-2 text-muted-foreground">Comprehensive APIs and tools for building communications applications</p>
          </div>
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {features.map((feature, i) => (
              <motion.div
                key={feature.title}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: i * 0.1 }}
              >
                <Card className="h-full transition-all hover:shadow-lg hover:-translate-y-1">
                  <CardHeader>
                    <div className="flex h-12 w-12 items-center justify-center rounded-lg bg-primary/10 mb-2">
                      <feature.icon className="h-6 w-6 text-primary" />
                    </div>
                    <CardTitle className="text-xl">{feature.title}</CardTitle>
                    <CardDescription className="text-sm">{feature.description}</CardDescription>
                  </CardHeader>
                </Card>
              </motion.div>
            ))}
          </div>
        </div>
      </section>

      {/* Pricing */}
      <section id="pricing" className="border-b py-20">
        <div className="container">
          <div className="text-center mb-12">
            <h2 className="text-3xl font-bold tracking-tight">Simple, Transparent Pricing</h2>
            <p className="mt-2 text-muted-foreground">Pay only for what you use. No hidden fees.</p>
          </div>
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-4">
            {pricing.map((plan) => (
              <Card key={plan.name} className={`relative ${plan.popular ? 'border-primary shadow-lg' : ''}`}>
                {plan.popular && (
                  <div className="absolute -top-3 left-1/2 -translate-x-1/2">
                    <Badge variant="default" className="px-3 py-1">Most Popular</Badge>
                  </div>
                )}
                <CardHeader>
                  <CardTitle className="text-xl">{plan.name}</CardTitle>
                  <div className="mt-2">
                    <span className="text-3xl font-bold">{plan.price}</span>
                    {plan.price !== 'Custom' && <span className="text-muted-foreground">/month</span>}
                  </div>
                  <CardDescription>{plan.desc}</CardDescription>
                </CardHeader>
                <CardContent className="space-y-3">
                  {[{ label: 'SMS', value: plan.sms }, { label: 'Voice', value: plan.voice }, { label: 'Numbers', value: plan.numbers }, { label: 'API Keys', value: plan.apiKeys }].map((item) => (
                    <div key={item.label} className="flex items-center justify-between text-sm">
                      <span className="text-muted-foreground">{item.label}</span>
                      <span className="font-medium">{item.value}</span>
                    </div>
                  ))}
                  <Button className="w-full mt-4" variant={plan.popular ? 'default' : 'outline'} asChild>
                    <Link href="/register">{plan.price === 'Custom' ? 'Contact Us' : 'Get Started'}</Link>
                  </Button>
                </CardContent>
              </Card>
            ))}
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="py-20">
        <div className="container">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight">Ready to Build?</h2>
            <p className="mt-2 text-muted-foreground text-lg">
              Start with free credits. No credit card required.
            </p>
            <div className="mt-8 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Button size="lg" className="w-full sm:w-auto text-base" asChild>
                <Link href="/register">Get Started Free</Link>
              </Button>
              <Button size="lg" variant="outline" className="w-full sm:w-auto text-base" asChild>
                <Link href="/docs">View API Reference</Link>
              </Button>
            </div>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t py-8">
        <div className="container flex flex-col items-center gap-4 md:flex-row md:justify-between">
          <div className="flex items-center gap-2 font-semibold">
            <Phone className="h-5 w-5 text-primary" />
            <span>IMS Cloud CPaaS</span>
          </div>
          <p className="text-sm text-muted-foreground"> 2024 IMS Cloud. All rights reserved.</p>
        </div>
      </footer>
    </div>
  );
}
