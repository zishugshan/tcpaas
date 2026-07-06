'use client';

import { useEffect, useState } from 'react';
import { Download, CreditCard, Building, Wallet } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { StatCard } from '@/components/dashboard/StatCard';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Progress } from '@/components/ui/progress';
import { API_ENDPOINTS } from '@/lib/constants';
import { apiGet } from '@/lib/api-client';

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

function formatCurrency(value: number): string {
  return `$${value.toFixed(2)}`;
}

function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

const statusBadge: Record<string, 'success' | 'warning' | 'destructive'> = {
  SENT: 'warning',
  DELIVERED: 'success',
  FAILED: 'destructive',
  QUEUED: 'warning',
};

export default function BillingPage() {
  const [messages, setMessages] = useState<BackendMessage[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiGet<MessagesResponse>(API_ENDPOINTS.SMS.LOGS)
      .then((data) => setMessages(data.messages ?? []))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const totalCost = messages.reduce((sum, m) => sum + m.cost, 0);
  const creditLimit = 5000;

  return (
    <div className="space-y-6">
      <PageHeader title="Billing" description="Manage your billing and payments">
        <Button variant="outline" size="sm">
          <Download className="mr-2 h-4 w-4" /> Export
        </Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-3">
        <StatCard
          title="Current Balance"
          value={formatCurrency(totalCost)}
          icon={Wallet}
        />
        <StatCard
          title="Spend This Month"
          value={formatCurrency(totalCost)}
          icon={CreditCard}
        />
        <StatCard title="Credit Limit" value={formatCurrency(creditLimit)} icon={Building} />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader>
            <CardTitle>Recent Transactions</CardTitle>
            <CardDescription>
              {loading
                ? 'Loading...'
                : `${messages.length} transaction${messages.length !== 1 ? 's' : ''} this month`}
            </CardDescription>
          </CardHeader>
          <CardContent>
            {loading ? (
              <div className="text-center py-8 text-muted-foreground">Loading transactions...</div>
            ) : messages.length === 0 ? (
              <div className="text-center py-8 text-muted-foreground">No transactions yet.</div>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Type</TableHead>
                    <TableHead>Description</TableHead>
                    <TableHead>Amount</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Date</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {messages.map((msg) => (
                    <TableRow key={msg.id}>
                      <TableCell>
                        <Badge variant="info" className="whitespace-nowrap">SMS</Badge>
                      </TableCell>
                      <TableCell className="max-w-[200px] truncate">
                        {msg.fromNumber} &rarr; {msg.toNumber}
                      </TableCell>
                      <TableCell>{formatCurrency(msg.cost)}</TableCell>
                      <TableCell>
                        <Badge variant={statusBadge[msg.status] ?? 'warning'}>
                          {msg.status.toLowerCase()}
                        </Badge>
                      </TableCell>
                      <TableCell className="text-muted-foreground text-sm">
                        {formatDate(msg.createdAt)}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>

        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>Payment Methods</CardTitle>
              <CardDescription>Manage your payment methods</CardDescription>
            </CardHeader>
            <CardContent>
              <div className="text-center py-8 text-muted-foreground text-sm">
                No payment methods on file.
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Spend Limit</CardTitle>
              <CardDescription>
                {loading ? 'Loading...' : `You've used ${totalCost > 0 ? Math.min(100, Math.round((totalCost / creditLimit) * 100)) : 0}% of your monthly limit`}
              </CardDescription>
            </CardHeader>
            <CardContent>
              <Progress value={totalCost > 0 ? Math.min(100, (totalCost / creditLimit) * 100) : 0} className="h-2" />
              <div className="flex justify-between mt-2 text-sm">
                <span className="text-muted-foreground">{formatCurrency(totalCost)} used</span>
                <span className="font-medium">{formatCurrency(creditLimit)} limit</span>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
