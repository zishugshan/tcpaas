'use client';

import { useEffect, useState } from 'react';
import { Download, Calendar, Filter } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { StatCard } from '@/components/dashboard/StatCard';
import { UsageChart } from '@/components/dashboard/UsageChart';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { API_ENDPOINTS } from '@/lib/constants';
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

interface DailyRow {
  date: string;
  sms: number;
  smsCost: number;
}

function groupByDate(messages: BackendMessage[]): { chart: UsageDataPoint[]; table: DailyRow[] } {
  const groups: Record<string, { sms: number; smsCost: number }> = {};
  for (const m of messages) {
    const date = m.createdAt.slice(0, 10);
    if (!groups[date]) groups[date] = { sms: 0, smsCost: 0 };
    groups[date].sms += 1;
    groups[date].smsCost += m.cost;
  }
  const entries = Object.entries(groups).sort(([a], [b]) => b.localeCompare(a));
  const chart = entries
    .slice()
    .reverse()
    .map(([date, v]) => ({
      date,
      sms: v.sms,
      voice: 0,
      cost: parseFloat(v.smsCost.toFixed(2)),
    }));
  const table = entries.map(([date, v]) => ({
    date,
    sms: v.sms,
    smsCost: parseFloat(v.smsCost.toFixed(2)),
  }));
  return { chart, table };
}

function formatDate(dateStr: string): string {
  return new Date(dateStr + 'T00:00:00Z').toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export default function UsagePage() {
  const [period, setPeriod] = useState('30d');
  const [loading, setLoading] = useState(true);
  const [messages, setMessages] = useState<BackendMessage[]>([]);
  const [totalElements, setTotalElements] = useState(0);

  useEffect(() => {
    apiGet<MessagesResponse>(API_ENDPOINTS.SMS.LOGS)
      .then((data) => {
        setMessages(data.messages ?? []);
        setTotalElements(data.totalElements ?? 0);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const totalCost = messages.reduce((s, m) => s + m.cost, 0);
  const avgCost = messages.length > 0 ? totalCost / messages.length : 0;

  const { chart, table } = groupByDate(messages);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Usage & Analytics"
        description="Monitor your API usage and costs"
      >
        <Select value={period} onValueChange={setPeriod}>
          <SelectTrigger className="w-32">
            <Calendar className="mr-2 h-4 w-4" />
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="7d">Last 7 days</SelectItem>
            <SelectItem value="30d">Last 30 days</SelectItem>
            <SelectItem value="90d">Last 90 days</SelectItem>
            <SelectItem value="1y">Last year</SelectItem>
          </SelectContent>
        </Select>
        <Button variant="outline" size="sm">
          <Download className="mr-2 h-4 w-4" /> Export
        </Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard title="Total SMS" value={loading ? '...' : totalElements.toLocaleString()} loading={loading} />
        <StatCard title="Total Voice (min)" value="0" loading={loading} />
        <StatCard title="Total Cost" value={loading ? '...' : `$${totalCost.toFixed(2)}`} loading={loading} />
        <StatCard title="Avg Cost/Unit" value={loading ? '...' : `$${avgCost.toFixed(4)}`} loading={loading} />
      </div>

      <UsageChart title="Usage Trends" data={chart} loading={loading} />

      <Card>
        <CardHeader>
          <CardTitle>Daily Breakdown</CardTitle>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="text-center py-8 text-muted-foreground">Loading...</div>
          ) : table.length === 0 ? (
            <div className="text-center py-8 text-muted-foreground">No usage data yet.</div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Date</TableHead>
                  <TableHead>SMS Sent</TableHead>
                  <TableHead>Voice Minutes</TableHead>
                  <TableHead>SMS Cost</TableHead>
                  <TableHead>Voice Cost</TableHead>
                  <TableHead>Total Cost</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {table.map((row) => (
                  <TableRow key={row.date}>
                    <TableCell className="font-medium">{formatDate(row.date)}</TableCell>
                    <TableCell>{row.sms.toLocaleString()}</TableCell>
                    <TableCell>0</TableCell>
                    <TableCell>${row.smsCost.toFixed(2)}</TableCell>
                    <TableCell>$0.00</TableCell>
                    <TableCell className="font-medium">${row.smsCost.toFixed(2)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
