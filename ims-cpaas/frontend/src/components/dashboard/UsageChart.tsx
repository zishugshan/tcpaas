'use client';

import { useState } from 'react';
import {
  LineChart,
  Line,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Legend,
} from 'recharts';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Skeleton } from '@/components/ui/skeleton';
import type { UsageDataPoint } from '@/types';

interface UsageChartProps {
  data?: UsageDataPoint[];
  loading?: boolean;
  title?: string;
}

const defaultData: UsageDataPoint[] = Array.from({ length: 30 }, (_, i) => ({
  date: new Date(Date.now() - (29 - i) * 86400000).toISOString().slice(0, 10),
  sms: Math.floor(Math.random() * 5000) + 500,
  voice: Math.floor(Math.random() * 2000) + 200,
  cost: parseFloat((Math.random() * 100 + 10).toFixed(2)),
}));

export function UsageChart({ data, loading, title = 'Usage Overview' }: UsageChartProps) {
  const [chartType, setChartType] = useState<'sms' | 'voice' | 'cost'>('sms');
  const chartData = data || defaultData;

  if (loading) {
    return (
      <Card>
        <CardHeader>
          <Skeleton className="h-5 w-40" />
        </CardHeader>
        <CardContent>
          <Skeleton className="h-[300px] w-full" />
        </CardContent>
      </Card>
    );
  }

  const colors = {
    sms: 'hsl(var(--chart-1))',
    voice: 'hsl(var(--chart-2))',
    cost: 'hsl(var(--chart-3))',
  };

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between">
        <CardTitle className="text-lg">{title}</CardTitle>
        <Tabs value={chartType} onValueChange={(v) => setChartType(v as typeof chartType)}>
          <TabsList>
            <TabsTrigger value="sms">SMS</TabsTrigger>
            <TabsTrigger value="voice">Voice</TabsTrigger>
            <TabsTrigger value="cost">Cost</TabsTrigger>
          </TabsList>
        </Tabs>
      </CardHeader>
      <CardContent>
        <ResponsiveContainer width="100%" height={300}>
          {chartType === 'cost' ? (
            <BarChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" className="stroke-muted" />
              <XAxis
                dataKey="date"
                tick={{ fontSize: 12 }}
                tickFormatter={(v: string) => new Date(v).toLocaleDateString('en-US', { month: 'short', day: 'numeric' })}
                className="text-muted-foreground"
              />
              <YAxis className="text-muted-foreground" tick={{ fontSize: 12 }} />
              <Tooltip
                contentStyle={{
                  background: 'hsl(var(--background))',
                  border: '1px solid hsl(var(--border))',
                  borderRadius: '8px',
                }}
                labelFormatter={(v: string) => new Date(v).toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })}
                formatter={(value: number) => [`$${value.toFixed(2)}`, 'Cost']}
              />
              <Bar dataKey="cost" fill={colors.cost} radius={[4, 4, 0, 0]} />
            </BarChart>
          ) : (
            <LineChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" className="stroke-muted" />
              <XAxis
                dataKey="date"
                tick={{ fontSize: 12 }}
                tickFormatter={(v: string) => new Date(v).toLocaleDateString('en-US', { month: 'short', day: 'numeric' })}
                className="text-muted-foreground"
              />
              <YAxis className="text-muted-foreground" tick={{ fontSize: 12 }} />
              <Tooltip
                contentStyle={{
                  background: 'hsl(var(--background))',
                  border: '1px solid hsl(var(--border))',
                  borderRadius: '8px',
                }}
                labelFormatter={(v: string) => new Date(v).toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })}
              />
              <Legend />
              {chartType === 'sms' && (
                <Line type="monotone" dataKey="sms" stroke={colors.sms} strokeWidth={2} dot={false} name="SMS Sent" />
              )}
              {chartType === 'voice' && (
                <Line type="monotone" dataKey="voice" stroke={colors.voice} strokeWidth={2} dot={false} name="Voice Minutes" />
              )}
            </LineChart>
          )}
        </ResponsiveContainer>
      </CardContent>
    </Card>
  );
}
