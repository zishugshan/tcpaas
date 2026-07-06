'use client';

import { useState } from 'react';
import { Search, Filter, Download, RefreshCw, Phone, PhoneIncoming, PhoneOutgoing } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { formatDate, formatDuration, formatCurrency } from '@/lib/utils';
import type { CallLog } from '@/types';

const calls: CallLog[] = Array.from({ length: 20 }, (_, i) => ({
  id: `call_${i}`,
  callSid: `CA${Math.random().toString(36).substring(2, 12).toUpperCase()}`,
  from: `+1555${String(1000 + Math.floor(Math.random() * 9000)).padStart(4, '0')}`,
  to: `+1555${String(1000 + Math.floor(Math.random() * 9000)).padStart(4, '0')}`,
  direction: Math.random() > 0.5 ? 'outbound' : 'inbound',
  status: ['completed', 'completed', 'completed', 'failed', 'no-answer', 'busy'][Math.floor(Math.random() * 6)] as CallLog['status'],
  duration: Math.floor(Math.random() * 600) + 10,
  cost: parseFloat((Math.random() * 2).toFixed(4)),
  startedAt: new Date(Date.now() - Math.random() * 7 * 86400000).toISOString(),
  endedAt: new Date(Date.now() - Math.random() * 7 * 86400000 + 600000).toISOString(),
}));

export default function VoiceCallsPage() {
  const [search, setSearch] = useState('');
  const [dirFilter, setDirFilter] = useState('all');

  const filtered = calls.filter((c) => {
    const matchesSearch = c.from.includes(search) || c.to.includes(search);
    const matchesDir = dirFilter === 'all' || c.direction === dirFilter;
    return matchesSearch && matchesDir;
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Call Logs" description="View and search call history">
        <Button variant="outline" size="sm"><Download className="mr-2 h-4 w-4" /> Export</Button>
        <Button variant="outline" size="sm"><RefreshCw className="mr-2 h-4 w-4" /> Refresh</Button>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search by number..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
            <Select value={dirFilter} onValueChange={setDirFilter}>
              <SelectTrigger className="w-36">
                <Filter className="mr-2 h-4 w-4" />
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Calls</SelectItem>
                <SelectItem value="inbound">Inbound</SelectItem>
                <SelectItem value="outbound">Outbound</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Call SID</TableHead>
                <TableHead>Direction</TableHead>
                <TableHead>From</TableHead>
                <TableHead>To</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Duration</TableHead>
                <TableHead>Cost</TableHead>
                <TableHead>Date</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((call) => (
                <TableRow key={call.id}>
                  <TableCell className="font-mono text-xs">{call.callSid}</TableCell>
                  <TableCell>
                    {call.direction === 'inbound' ? <PhoneIncoming className="h-4 w-4 text-blue-500" /> : <PhoneOutgoing className="h-4 w-4 text-green-500" />}
                  </TableCell>
                  <TableCell className="font-mono text-sm">{call.from}</TableCell>
                  <TableCell className="font-mono text-sm">{call.to}</TableCell>
                  <TableCell>
                    <Badge variant={call.status === 'completed' ? 'success' : call.status === 'failed' ? 'destructive' : call.status === 'busy' ? 'warning' : 'secondary'}>
                      {call.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{formatDuration(call.duration)}</TableCell>
                  <TableCell>{formatCurrency(call.cost)}</TableCell>
                  <TableCell className="text-muted-foreground text-sm">{formatDate(call.startedAt)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}
