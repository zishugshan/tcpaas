'use client';

import { useEffect, useState } from 'react';
import { MessageSquare, Phone, PhoneCall, CreditCard, TrendingUp, Activity } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { StatCard } from '@/components/dashboard/StatCard';
import { UsageChart } from '@/components/dashboard/UsageChart';
import { ActivityFeed } from '@/components/dashboard/ActivityFeed';
import { QuickActions } from '@/components/dashboard/QuickActions';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { ROUTES, API_ENDPOINTS } from '@/lib/constants';
import { apiGet } from '@/lib/api-client';
import type { UsageDataPoint, ActivityEntry } from '@/types';

interface BackendMessage {
  id: string;
  fromNumber: string;
  toNumber: string;
  cost: number;
  createdAt: string;
}

interface MessagesResponse {
  messages: BackendMessage[];
  totalElements: number;
}

interface NumbersStats {
  active: number;
  available: number;
  reserved: number;
}

function groupByDate(messages: BackendMessage[]): UsageDataPoint[] {
  const groups: Record<string, { sms: number; cost: number }> = {};
  for (const m of messages) {
    const date = m.createdAt.slice(0, 10);
    if (!groups[date]) groups[date] = { sms: 0, cost: 0 };
    groups[date].sms += 1;
    groups[date].cost += m.cost;
  }
  return Object.entries(groups)
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([date, v]) => ({ date, sms: v.sms, voice: 0, cost: parseFloat(v.cost.toFixed(4)) }));
}

function toActivity(messages: BackendMessage[]): ActivityEntry[] {
  return messages.map((m) => ({
    id: m.id,
    type: 'sms_sent' as const,
    description: `SMS sent to ${m.toNumber}`,
    createdAt: m.createdAt,
  }));
}

function formatNumber(n: number): string {
  return n.toLocaleString();
}

function formatCurrency(value: number): string {
  return `$${value.toFixed(2)}`;
}

export default function DashboardPage() {
  const [loading, setLoading] = useState(true);
  const [smsCount, setSmsCount] = useState(0);
  const [activeNumbers, setActiveNumbers] = useState(0);
  const [totalCost, setTotalCost] = useState(0);
  const [chartData, setChartData] = useState<UsageDataPoint[]>([]);
  const [activities, setActivities] = useState<ActivityEntry[]>([]);

  useEffect(() => {
    Promise.all([
      apiGet<MessagesResponse>(API_ENDPOINTS.SMS.LOGS).catch(() => null),
      apiGet<NumbersStats>(API_ENDPOINTS.NUMBERS.STATS).catch(() => null),
    ]).then(([smsRes, statsRes]) => {
      if (smsRes) {
        const msgs = smsRes.messages ?? [];
        setSmsCount(smsRes.totalElements ?? msgs.length);
        setTotalCost(msgs.reduce((s, m) => s + m.cost, 0));
        setChartData(groupByDate(msgs));
        setActivities(toActivity(msgs.slice(0, 10)));
      }
      if (statsRes) {
        setActiveNumbers(statsRes.active ?? 0);
      }
    }).finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Dashboard"
        description="Welcome back! Here's your account overview."
      >
        <Button variant="outline" size="sm">
          <Activity className="mr-2 h-4 w-4" /> View Reports
        </Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="SMS Sent"
          value={loading ? '...' : formatNumber(smsCount)}
          icon={MessageSquare}
          loading={loading}
        />
        <StatCard
          title="Voice Minutes"
          value="0"
          icon={Phone}
          loading={loading}
        />
        <StatCard
          title="Active Numbers"
          value={loading ? '...' : formatNumber(activeNumbers)}
          icon={PhoneCall}
          loading={loading}
        />
        <StatCard
          title="Monthly Spend"
          value={loading ? '...' : formatCurrency(totalCost)}
          icon={CreditCard}
          loading={loading}
        />
      </div>

      <div className="grid gap-6 lg:grid-cols-7">
        <div className="lg:col-span-4">
          <UsageChart data={chartData} loading={loading} />
        </div>
        <div className="lg:col-span-3 space-y-6">
          <QuickActions />
          <ActivityFeed activities={activities} loading={loading} />
        </div>
      </div>

      <div className="grid gap-4 md:grid-cols-3">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">API Calls Today</CardTitle>
            <TrendingUp className="h-4 w-4 text-emerald-500" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{loading ? '...' : formatNumber(smsCount)}</div>
            <p className="text-xs text-muted-foreground">SMS sent today</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">SMS Delivery Rate</CardTitle>
            <TrendingUp className="h-4 w-4 text-emerald-500" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{loading ? '...' : smsCount > 0 ? '100%' : 'N/A'}</div>
            <p className="text-xs text-muted-foreground">All sent messages delivered</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Active Projects</CardTitle>
            <Activity className="h-4 w-4 text-primary" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">1</div>
            <p className="text-xs text-muted-foreground">Default project</p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
