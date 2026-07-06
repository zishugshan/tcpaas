'use client';

import { useEffect, useState } from 'react';
import { Search, Filter, Download, RefreshCw } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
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
  deliveredAt?: string;
  errorCode?: string;
}

interface MessagesResponse {
  messages: BackendMessage[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

function mapStatus(status: string): string {
  const s = status.toLowerCase();
  if (s === 'sent') return 'sent';
  if (s === 'delivered') return 'delivered';
  if (s === 'failed') return 'failed';
  if (s === 'queued') return 'queued';
  return s;
}

const statusVariant: Record<string, 'success' | 'destructive' | 'info' | 'warning'> = {
  delivered: 'success',
  failed: 'destructive',
  sent: 'info',
  queued: 'warning',
};

function formatCost(cost: number): string {
  return `$${cost.toFixed(4)}`;
}

function formatDate(iso: string): string {
  const d = new Date(iso);
  return d.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export default function SMSLogsPage() {
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [messages, setMessages] = useState<BackendMessage[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchMessages = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await apiGet<MessagesResponse>(API_ENDPOINTS.SMS.LOGS);
      setMessages(data.messages ?? []);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Failed to load messages');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMessages();
  }, []);

  const filtered = messages.filter((log) => {
    const q = search.toLowerCase();
    const matchesSearch = !q || log.toNumber.includes(q) || log.fromNumber.includes(q);
    const matchesStatus = statusFilter === 'all' || mapStatus(log.status) === statusFilter;
    return matchesSearch && matchesStatus;
  });

  return (
    <div className="space-y-6">
      <PageHeader title="SMS Logs" description="View and search SMS message history">
        <Button variant="outline" size="sm"><Download className="mr-2 h-4 w-4" /> Export</Button>
        <Button variant="outline" size="sm" onClick={fetchMessages} disabled={loading}>
          <RefreshCw className={`mr-2 h-4 w-4 ${loading ? 'animate-spin' : ''}`} /> Refresh
        </Button>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search by number..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
            <Select value={statusFilter} onValueChange={setStatusFilter}>
              <SelectTrigger className="w-32">
                <Filter className="mr-2 h-4 w-4" />
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Status</SelectItem>
                <SelectItem value="delivered">Delivered</SelectItem>
                <SelectItem value="sent">Sent</SelectItem>
                <SelectItem value="failed">Failed</SelectItem>
                <SelectItem value="queued">Queued</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="text-center py-8 text-muted-foreground">Loading messages...</div>
          ) : error ? (
            <div className="text-center py-8 text-destructive">{error}</div>
          ) : filtered.length === 0 ? (
            <div className="text-center py-8 text-muted-foreground">No messages found.</div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>From</TableHead>
                  <TableHead>To</TableHead>
                  <TableHead>Message</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Segments</TableHead>
                  <TableHead>Cost</TableHead>
                  <TableHead>Date</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filtered.map((log) => (
                  <TableRow key={log.id}>
                    <TableCell className="font-mono text-sm">{log.fromNumber}</TableCell>
                    <TableCell className="font-mono text-sm">{log.toNumber}</TableCell>
                    <TableCell className="max-w-[200px] truncate">{log.body}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariant[mapStatus(log.status)] ?? 'warning'}>
                        {mapStatus(log.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>{log.segmentCount}</TableCell>
                    <TableCell>{formatCost(log.cost)}</TableCell>
                    <TableCell className="text-muted-foreground text-sm">{formatDate(log.createdAt)}</TableCell>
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
