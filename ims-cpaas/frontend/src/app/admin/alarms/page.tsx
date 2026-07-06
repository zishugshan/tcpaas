'use client';

import { useState } from 'react';
import { Bell, AlertTriangle, CheckCheck, Filter, RefreshCw } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { formatDate } from '@/lib/utils';
import type { Alarm } from '@/types';

const alarms: Alarm[] = [
  { id: '1', severity: 'critical', category: 'network', title: 'HSS Replication Lag > 60s', description: 'Database replication lag on hss-pri exceeds threshold', source: 'hss-pri', acknowledged: false, createdAt: new Date().toISOString() },
  { id: '2', severity: 'major', category: 'system', title: 'SBC CPU > 80%', description: 'sbc-01 CPU utilization at 72% for 15 minutes', source: 'sbc-01', acknowledged: false, createdAt: new Date(Date.now() - 1800000).toISOString() },
  { id: '3', severity: 'major', category: 'service', title: 'SMSC Queue Depth High', description: 'Message queue depth exceeded 100K on smsc-01', source: 'smsc-01', acknowledged: true, acknowledgedBy: 'admin', acknowledgedAt: new Date(Date.now() - 3600000).toISOString(), createdAt: new Date(Date.now() - 5400000).toISOString() },
  { id: '4', severity: 'minor', category: 'security', title: 'Certificate Expiring', description: 'API gateway TLS certificate expires in 7 days', source: 'api-gw-01', acknowledged: false, createdAt: new Date(Date.now() - 86400000).toISOString() },
  { id: '5', severity: 'minor', category: 'billing', title: 'Invoice Threshold', description: '5 subscribers exceeded 90% of billing limit', source: 'billing-svc', acknowledged: true, acknowledgedBy: 'admin', acknowledgedAt: new Date(Date.now() - 172800000).toISOString(), createdAt: new Date(Date.now() - 259200000).toISOString() },
  { id: '6', severity: 'warning', category: 'network', title: 'Media Latency Spike', description: 'Average media latency increased to 150ms on mgw-01', source: 'mgw-01', acknowledged: true, acknowledgedBy: 'ops', acknowledgedAt: new Date(Date.now() - 3600000).toISOString(), resolvedAt: new Date(Date.now() - 1800000).toISOString(), createdAt: new Date(Date.now() - 7200000).toISOString() },
];

export default function AlarmsPage() {
  const [sevFilter, setSevFilter] = useState('all');

  const filtered = sevFilter === 'all' ? alarms : alarms.filter((a) => a.severity === sevFilter);

  return (
    <div className="space-y-6">
      <PageHeader title="Alarms" description="System alerts and notifications">
        <Button variant="outline" size="sm"><CheckCheck className="mr-2 h-4 w-4" /> Acknowledge All</Button>
        <Button variant="outline" size="sm"><RefreshCw className="mr-2 h-4 w-4" /> Refresh</Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-4">
        <Card><CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Critical</CardTitle></CardHeader><CardContent><div className="text-2xl font-bold text-destructive">1</div></CardContent></Card>
        <Card><CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Major</CardTitle></CardHeader><CardContent><div className="text-2xl font-bold text-amber-500">2</div></CardContent></Card>
        <Card><CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Minor</CardTitle></CardHeader><CardContent><div className="text-2xl font-bold text-blue-500">2</div></CardContent></Card>
        <Card><CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Warning</CardTitle></CardHeader><CardContent><div className="text-2xl font-bold text-muted-foreground">1</div></CardContent></Card>
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center gap-4">
            <Select value={sevFilter} onValueChange={setSevFilter}>
              <SelectTrigger className="w-40"><Filter className="mr-2 h-4 w-4" /><SelectValue /></SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Severities</SelectItem>
                <SelectItem value="critical">Critical</SelectItem>
                <SelectItem value="major">Major</SelectItem>
                <SelectItem value="minor">Minor</SelectItem>
                <SelectItem value="warning">Warning</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Severity</TableHead>
                <TableHead>Category</TableHead>
                <TableHead>Title</TableHead>
                <TableHead>Source</TableHead>
                <TableHead>Acknowledged</TableHead>
                <TableHead>Created</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((alarm) => (
                <TableRow key={alarm.id}>
                  <TableCell>
                    <Badge variant={alarm.severity === 'critical' ? 'destructive' : alarm.severity === 'major' ? 'warning' : alarm.severity === 'minor' ? 'info' : 'secondary'}>
                      {alarm.severity}
                    </Badge>
                  </TableCell>
                  <TableCell className="capitalize">{alarm.category}</TableCell>
                  <TableCell>
                    <div>
                      <p className="font-medium">{alarm.title}</p>
                      <p className="text-xs text-muted-foreground">{alarm.description}</p>
                    </div>
                  </TableCell>
                  <TableCell className="font-mono text-xs">{alarm.source}</TableCell>
                  <TableCell>
                    {alarm.acknowledged ? (
                      <Badge variant="success">Yes</Badge>
                    ) : (
                      <Badge variant="secondary">No</Badge>
                    )}
                  </TableCell>
                  <TableCell className="text-muted-foreground text-sm">{formatDate(alarm.createdAt, 'relative')}</TableCell>
                  <TableCell className="text-right">
                    <Button variant="ghost" size="sm"><CheckCheck className="h-4 w-4" /></Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}
