'use client';

import { useState } from 'react';
import { Search, Filter, Download, RefreshCw } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { formatDate, formatDuration } from '@/lib/utils';
import type { CDR } from '@/types';

const cdrs: CDR[] = Array.from({ length: 20 }, (_, i) => ({
  id: `cdr_${i}`,
  callSid: `CA${Math.random().toString(36).substring(2, 12).toUpperCase()}`,
  sourceNumber: `+1555${String(1000 + Math.floor(Math.random() * 9000)).padStart(4, '0')}`,
  destinationNumber: `+1555${String(1000 + Math.floor(Math.random() * 9000)).padStart(4, '0')}`,
  direction: Math.random() > 0.5 ? 'inbound' : 'outbound',
  duration: Math.floor(Math.random() * 600) + 5,
  cost: parseFloat((Math.random() * 2).toFixed(4)),
  rate: parseFloat((Math.random() * 0.01).toFixed(4)),
  codec: ['PCMA', 'PCMU', 'G729', 'G722'][Math.floor(Math.random() * 4)]!,
  mediaIp: `10.0.${Math.floor(Math.random() * 255)}.${Math.floor(Math.random() * 255)}`,
  mediaPort: 10000 + Math.floor(Math.random() * 60000),
  pdd: parseFloat((Math.random() * 2).toFixed(1)),
  mos: parseFloat((3 + Math.random() * 2).toFixed(1)),
  callerId: `+1555${String(1000 + Math.floor(Math.random() * 9000)).padStart(4, '0')}`,
  callType: Math.random() > 0.8 ? 'video' : Math.random() > 0.5 ? 'voice' : 'sms',
  startTime: new Date(Date.now() - Math.random() * 7 * 86400000).toISOString(),
  endTime: new Date(Date.now() - Math.random() * 7 * 86400000 + 600000).toISOString(),
  sipCodes: { invite: 200, bye: 200 },
}));

export default function CDRsPage() {
  const [search, setSearch] = useState('');
  const [dirFilter, setDirFilter] = useState('all');

  const filtered = cdrs.filter((cdr) => {
    const matchesSearch = cdr.sourceNumber.includes(search) || cdr.destinationNumber.includes(search) || cdr.callSid.toLowerCase().includes(search.toLowerCase());
    const matchesDir = dirFilter === 'all' || cdr.direction === dirFilter;
    return matchesSearch && matchesDir;
  });

  return (
    <div className="space-y-6">
      <PageHeader title="CDR Viewer" description="Call Detail Records">
        <Button variant="outline" size="sm"><Download className="mr-2 h-4 w-4" /> Export CSV</Button>
        <Button variant="outline" size="sm"><RefreshCw className="mr-2 h-4 w-4" /> Refresh</Button>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search by number or Call SID..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
            <Select value={dirFilter} onValueChange={setDirFilter}>
              <SelectTrigger className="w-36"><Filter className="mr-2 h-4 w-4" /><SelectValue /></SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All</SelectItem>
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
                <TableHead>Type</TableHead>
                <TableHead>Direction</TableHead>
                <TableHead>Source</TableHead>
                <TableHead>Destination</TableHead>
                <TableHead>Duration</TableHead>
                <TableHead>Cost</TableHead>
                <TableHead>MOS</TableHead>
                <TableHead>Codec</TableHead>
                <TableHead>Start Time</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((cdr) => (
                <TableRow key={cdr.id}>
                  <TableCell className="font-mono text-xs">{cdr.callSid}</TableCell>
                  <TableCell><Badge variant="secondary" className="text-xs">{cdr.callType}</Badge></TableCell>
                  <TableCell className="capitalize text-xs">{cdr.direction}</TableCell>
                  <TableCell className="font-mono text-xs">{cdr.sourceNumber}</TableCell>
                  <TableCell className="font-mono text-xs">{cdr.destinationNumber}</TableCell>
                  <TableCell>{formatDuration(cdr.duration)}</TableCell>
                  <TableCell>${cdr.cost.toFixed(4)}</TableCell>
                  <TableCell>
                    <span className={cdr.mos >= 4 ? 'text-emerald-500' : cdr.mos >= 3 ? 'text-amber-500' : 'text-destructive'}>
                      {cdr.mos}
                    </span>
                  </TableCell>
                  <TableCell className="font-mono text-xs">{cdr.codec}</TableCell>
                  <TableCell className="text-xs text-muted-foreground">{formatDate(cdr.startTime)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}
