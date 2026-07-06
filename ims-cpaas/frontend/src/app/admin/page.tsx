'use client';

import { Shield, Users, Server, Bell, Activity, Database, AlertTriangle, CheckCircle2, XCircle } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { StatCard } from '@/components/dashboard/StatCard';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { formatDate } from '@/lib/utils';

const nodes = [
  { id: '1', name: 'SMSC-01', type: 'smsc', status: 'up', cpu: 45, memory: 62, load: 0.8, responseTime: 12, version: '4.2.1' },
  { id: '2', name: 'MGW-01', type: 'mgw', status: 'up', cpu: 38, memory: 55, load: 0.6, responseTime: 8, version: '3.8.0' },
  { id: '3', name: 'SBC-01', type: 'sbc', status: 'up', cpu: 72, memory: 81, load: 1.2, responseTime: 15, version: '2.1.3' },
  { id: '4', name: 'HSS-PRI', type: 'hss', status: 'degraded', cpu: 88, memory: 92, load: 2.1, responseTime: 45, version: '5.0.0' },
  { id: '5', name: 'API-GW-01', type: 'api-gateway', status: 'up', cpu: 34, memory: 48, load: 0.4, responseTime: 5, version: '3.2.0' },
];

const alarms = [
  { id: '1', severity: 'critical', title: 'HSS Replication Lag', source: 'hss-pri', createdAt: new Date().toISOString() },
  { id: '2', severity: 'major', title: 'SBC CPU Threshold Exceeded', source: 'sbc-01', createdAt: new Date(Date.now() - 3600000).toISOString() },
  { id: '3', severity: 'minor', title: 'Certificate Expiring in 7 Days', source: 'api-gw-01', createdAt: new Date(Date.now() - 7200000).toISOString() },
];

export default function AdminDashboardPage() {
  return (
    <div className="space-y-6">
      <PageHeader title="Admin Dashboard" description="System overview and health monitoring" />

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-5">
        <StatCard title="Total Nodes" value="12" icon={Server} />
        <StatCard title="Active Subscribers" value="1,247" icon={Users} />
        <StatCard title="System Health" value="Degraded" icon={Activity} />
        <StatCard title="Active Alarms" value="3" icon={Bell} />
        <StatCard title="CDR Records (24h)" value="84,203" icon={Database} />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader>
            <CardTitle>Node Status</CardTitle>
          </CardHeader>
          <CardContent>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Node</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>CPU</TableHead>
                  <TableHead>Memory</TableHead>
                  <TableHead>Load</TableHead>
                  <TableHead>Response</TableHead>
                  <TableHead>Version</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {nodes.map((node) => (
                  <TableRow key={node.id}>
                    <TableCell className="font-medium font-mono text-sm">{node.name}</TableCell>
                    <TableCell><Badge variant="secondary" className="text-xs uppercase">{node.type}</Badge></TableCell>
                    <TableCell>
                      <Badge variant={node.status === 'up' ? 'success' : node.status === 'degraded' ? 'warning' : 'destructive'}>
                        {node.status === 'up' ? <CheckCircle2 className="mr-1 h-3 w-3" /> : <XCircle className="mr-1 h-3 w-3" />}
                        {node.status}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      <div className="flex items-center gap-2">
                        <div className="h-2 w-16 rounded-full bg-secondary">
                          <div className={`h-full rounded-full ${node.cpu > 80 ? 'bg-destructive' : node.cpu > 60 ? 'bg-amber-500' : 'bg-emerald-500'}`} style={{ width: `${node.cpu}%` }} />
                        </div>
                        <span className="text-xs">{node.cpu}%</span>
                      </div>
                    </TableCell>
                    <TableCell>
                      <div className="flex items-center gap-2">
                        <div className="h-2 w-16 rounded-full bg-secondary">
                          <div className={`h-full rounded-full ${node.memory > 80 ? 'bg-destructive' : node.memory > 60 ? 'bg-amber-500' : 'bg-emerald-500'}`} style={{ width: `${node.memory}%` }} />
                        </div>
                        <span className="text-xs">{node.memory}%</span>
                      </div>
                    </TableCell>
                    <TableCell className="text-xs">{node.load}</TableCell>
                    <TableCell className="text-xs">{node.responseTime}ms</TableCell>
                    <TableCell className="text-xs font-mono">{node.version}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Active Alarms</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            {alarms.map((alarm) => (
              <div key={alarm.id} className="flex items-start gap-3 rounded-lg border p-3">
                <AlertTriangle className={`h-5 w-5 mt-0.5 ${alarm.severity === 'critical' ? 'text-destructive' : alarm.severity === 'major' ? 'text-amber-500' : 'text-muted-foreground'}`} />
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-medium">{alarm.title}</p>
                  <p className="text-xs text-muted-foreground">{alarm.source} • {formatDate(alarm.createdAt, 'relative')}</p>
                </div>
                <Badge variant={alarm.severity === 'critical' ? 'destructive' : alarm.severity === 'major' ? 'warning' : 'secondary'}>
                  {alarm.severity}
                </Badge>
              </div>
            ))}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
