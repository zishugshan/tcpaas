'use client';

import { useEffect, useState } from 'react';
import { Phone, PhoneCall, Users, Globe, TrendingUp, Activity } from 'lucide-react';
import Link from 'next/link';
import { PageHeader } from '@/components/layout/PageHeader';
import { StatCard } from '@/components/dashboard/StatCard';
import { UsageChart } from '@/components/dashboard/UsageChart';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { ROUTES, API_ENDPOINTS } from '@/lib/constants';
import { apiGet } from '@/lib/api-client';
import type { UsageDataPoint } from '@/types';

interface CallRecord {
  id: string;
  fromNumber: string;
  toNumber: string;
  direction: string;
  status: string;
  duration: number;
  cost: number;
  createdAt: string;
}

function formatNumber(n: number): string {
  return n.toLocaleString();
}

function formatMinutes(seconds: number): string {
  const mins = Math.floor(seconds / 60);
  const secs = seconds % 60;
  return `${mins}m ${secs}s`;
}

export default function VoiceDashboardPage() {
  const [loading, setLoading] = useState(true);
  const [calls, setCalls] = useState<CallRecord[]>([]);
  const [chartData, setChartData] = useState<UsageDataPoint[]>([]);

  useEffect(() => {
    apiGet<CallRecord[]>(API_ENDPOINTS.VOICE.CALLS)
      .then((data) => {
        const list = data ?? [];
        setCalls(list);
        const groups: Record<string, number> = {};
        for (const c of list) {
          const date = c.createdAt.slice(0, 10);
          groups[date] = (groups[date] || 0) + (c.duration || 0);
        }
        setChartData(
          Object.entries(groups)
            .sort(([a], [b]) => a.localeCompare(b))
            .map(([date, voice]) => ({
              date,
              sms: 0,
              voice: Math.round(voice / 60),
              cost: 0,
            }))
        );
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const totalMinutes = Math.round(calls.reduce((s, c) => s + (c.duration || 0), 0) / 60);
  const totalCalls = calls.length;
  const avgDuration = totalCalls > 0 ? Math.round(calls.reduce((s, c) => s + (c.duration || 0), 0) / totalCalls) : 0;

  return (
    <div className="space-y-6">
      <PageHeader title="Voice Dashboard" description="Voice call analytics and management">
        <Button asChild><Link href={ROUTES.VOICE_CALLS}>View Calls</Link></Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard title="Total Minutes" value={loading ? '...' : formatNumber(totalMinutes)} icon={Phone} loading={loading} />
        <StatCard title="Total Calls" value={loading ? '...' : formatNumber(totalCalls)} icon={PhoneCall} loading={loading} />
        <StatCard title="Active Conferences" value="0" icon={Users} loading={loading} />
        <StatCard title="Active Trunks" value="0" icon={Globe} loading={loading} />
      </div>

      <UsageChart title="Voice Usage (Minutes)" data={chartData} loading={loading} />

      <div className="grid gap-4 md:grid-cols-3">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Avg. Call Duration</CardTitle>
            <Activity className="h-4 w-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{loading ? '...' : totalCalls > 0 ? formatMinutes(avgDuration) : 'N/A'}</div>
            <p className="text-xs text-muted-foreground">Across all calls</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Answer Rate</CardTitle>
            <TrendingUp className="h-4 w-4 text-emerald-500" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{loading ? '...' : 'N/A'}</div>
            <p className="text-xs text-muted-foreground">No call data available</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Total Cost</CardTitle>
            <Activity className="h-4 w-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{loading ? '...' : `$${calls.reduce((s, c) => s + (c.cost || 0), 0).toFixed(2)}`}</div>
            <p className="text-xs text-muted-foreground">{totalCalls} call{totalCalls !== 1 ? 's' : ''}</p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
