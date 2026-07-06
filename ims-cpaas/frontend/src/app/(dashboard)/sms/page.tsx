'use client';

import { useEffect, useState } from 'react';
import { MessageSquare, Send, FileText, Activity, TrendingUp, Users, CheckCircle2, XCircle } from 'lucide-react';
import Link from 'next/link';
import { PageHeader } from '@/components/layout/PageHeader';
import { StatCard } from '@/components/dashboard/StatCard';
import { UsageChart } from '@/components/dashboard/UsageChart';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { ROUTES, API_ENDPOINTS } from '@/lib/constants';
import { apiGet } from '@/lib/api-client';
import type { UsageDataPoint } from '@/types';

interface BackendMessage {
  id: string;
  fromNumber: string;
  toNumber: string;
  body: string;
  status: string;
  segmentCount: number;
  cost: number;
  createdAt: string;
}

interface MessagesResponse {
  messages: BackendMessage[];
  totalElements: number;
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

function formatNumber(n: number): string {
  return n.toLocaleString();
}

export default function SMSDashboardPage() {
  const [loading, setLoading] = useState(true);
  const [messages, setMessages] = useState<BackendMessage[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [chartData, setChartData] = useState<UsageDataPoint[]>([]);

  useEffect(() => {
    apiGet<MessagesResponse>(API_ENDPOINTS.SMS.LOGS)
      .then((data) => {
        const msgs = data.messages ?? [];
        setMessages(msgs);
        setTotalElements(data.totalElements ?? msgs.length);
        setChartData(groupByDate(msgs));
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const delivered = messages.filter((m) => m.status === 'DELIVERED').length;
  const failed = messages.filter((m) => m.status === 'FAILED').length;
  const sent = messages.filter((m) => m.status === 'SENT').length;
  const sentTotal = delivered + failed + sent;
  const deliveryRate = sentTotal > 0 ? ((delivered + sent) / sentTotal) * 100 : 0;
  const avgSegments = messages.length > 0
    ? messages.reduce((s, m) => s + (m.segmentCount ?? 1), 0) / messages.length
    : 0;
  const uniqueSenders = new Set(messages.map((m) => m.fromNumber)).size;

  return (
    <div className="space-y-6">
      <PageHeader title="SMS Dashboard" description="Messaging analytics and management">
        <Button asChild>
          <Link href={ROUTES.SMS_SEND}>
            <Send className="mr-2 h-4 w-4" /> Send SMS
          </Link>
        </Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard title="Total Sent" value={loading ? '...' : formatNumber(totalElements)} icon={MessageSquare} loading={loading} />
        <StatCard title="Delivered" value={loading ? '...' : formatNumber(delivered)} icon={CheckCircle2} loading={loading} />
        <StatCard title="Failed" value={loading ? '...' : formatNumber(failed)} icon={XCircle} loading={loading} />
        <StatCard title="Delivery Rate" value={loading ? '...' : (sentTotal > 0 ? deliveryRate.toFixed(1) : 'N/A') + '%'} icon={TrendingUp} loading={loading} />
      </div>

      <UsageChart title="SMS Volume" data={chartData} loading={loading} />

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Recent Campaigns</CardTitle>
          </CardHeader>
          <CardContent>
            {loading ? (
              <div className="text-center py-8 text-muted-foreground">Loading...</div>
            ) : messages.length === 0 ? (
              <div className="text-center py-8 text-muted-foreground">No messages yet.</div>
            ) : (
              <div className="space-y-4">
                {messages.slice(0, 10).map((msg) => (
                  <div key={msg.id} className="flex items-center justify-between border-b pb-3 last:border-0 last:pb-0">
                    <div>
                      <p className="font-medium text-sm truncate max-w-[200px]">{msg.body}</p>
                      <p className="text-sm text-muted-foreground">{msg.fromNumber} &rarr; {msg.toNumber}</p>
                    </div>
                    <div className="text-right">
                      <span className={`text-sm font-medium ${msg.status === 'DELIVERED' ? 'text-emerald-500' : msg.status === 'FAILED' ? 'text-red-500' : 'text-amber-500'}`}>
                        {msg.status.toLowerCase()}
                      </span>
                      <p className="text-xs text-muted-foreground">{msg.segmentCount} segment{msg.segmentCount !== 1 ? 's' : ''}</p>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardTitle>Quick Stats</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Users className="h-4 w-4 text-muted-foreground" />
                <span className="text-sm">Active Senders</span>
              </div>
              <span className="font-medium">{loading ? '...' : uniqueSenders}</span>
            </div>
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <FileText className="h-4 w-4 text-muted-foreground" />
                <span className="text-sm">Templates</span>
              </div>
              <span className="font-medium">0</span>
            </div>
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Activity className="h-4 w-4 text-muted-foreground" />
                <span className="text-sm">Avg. Segments/Message</span>
              </div>
              <span className="font-medium">{loading ? '...' : avgSegments.toFixed(1)}</span>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
