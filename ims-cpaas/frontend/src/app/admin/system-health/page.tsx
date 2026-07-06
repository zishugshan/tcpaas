'use client';

import { CheckCircle2, XCircle, AlertTriangle, Activity, RefreshCw } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Progress } from '@/components/ui/progress';
import { formatDate } from '@/lib/utils';

const nodes = [
  { id: '1', name: 'SMSC-01', type: 'smsc', status: 'up', cpu: 45, memory: 62, load: 0.8, responseTime: 12, version: '4.2.1', lastSeen: new Date().toISOString(), region: 'us-east-1' },
  { id: '2', name: 'SMSC-02', type: 'smsc', status: 'up', cpu: 52, memory: 58, load: 0.9, responseTime: 14, version: '4.2.1', lastSeen: new Date().toISOString(), region: 'eu-west-1' },
  { id: '3', name: 'MGW-01', type: 'mgw', status: 'up', cpu: 38, memory: 55, load: 0.6, responseTime: 8, version: '3.8.0', lastSeen: new Date().toISOString(), region: 'us-east-1' },
  { id: '4', name: 'MGW-02', type: 'mgw', status: 'up', cpu: 41, memory: 52, load: 0.7, responseTime: 9, version: '3.8.0', lastSeen: new Date().toISOString(), region: 'eu-west-1' },
  { id: '5', name: 'SBC-01', type: 'sbc', status: 'up', cpu: 72, memory: 81, load: 1.2, responseTime: 15, version: '2.1.3', lastSeen: new Date().toISOString(), region: 'us-east-1' },
  { id: '6', name: 'HSS-PRI', type: 'hss', status: 'degraded', cpu: 88, memory: 92, load: 2.1, responseTime: 45, version: '5.0.0', lastSeen: new Date().toISOString(), region: 'us-east-1' },
  { id: '7', name: 'API-GW-01', type: 'api-gateway', status: 'up', cpu: 34, memory: 48, load: 0.4, responseTime: 5, version: '3.2.0', lastSeen: new Date().toISOString(), region: 'us-east-1' },
  { id: '8', name: 'DB-PRI', type: 'database', status: 'up', cpu: 28, memory: 72, load: 0.3, responseTime: 3, version: '15.1', lastSeen: new Date().toISOString(), region: 'us-east-1' },
  { id: '9', name: 'CACHE-01', type: 'cache', status: 'up', cpu: 22, memory: 45, load: 0.2, responseTime: 1, version: '7.2.0', lastSeen: new Date().toISOString(), region: 'us-east-1' },
];

export default function SystemHealthPage() {
  const upCount = nodes.filter((n) => n.status === 'up').length;
  const healthPercent = Math.round((upCount / nodes.length) * 100);

  return (
    <div className="space-y-6">
      <PageHeader title="System Health" description="Infrastructure monitoring and node status">
        <Button variant="outline" size="sm"><RefreshCw className="mr-2 h-4 w-4" /> Refresh</Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-4">
        <Card>
          <CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Overall Health</CardTitle></CardHeader>
          <CardContent>
            <div className="flex items-center gap-2">
              <div className={`h-3 w-3 rounded-full ${healthPercent >= 90 ? 'bg-emerald-500' : healthPercent >= 70 ? 'bg-amber-500' : 'bg-destructive'}`} />
              <span className="text-2xl font-bold">{healthPercent}%</span>
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Nodes Up</CardTitle></CardHeader>
          <CardContent>
            <div className="flex items-center gap-2">
              <CheckCircle2 className="h-5 w-5 text-emerald-500" />
              <span className="text-2xl font-bold">{upCount}/{nodes.length}</span>
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Degraded</CardTitle></CardHeader>
          <CardContent>
            <div className="flex items-center gap-2">
              <AlertTriangle className="h-5 w-5 text-amber-500" />
              <span className="text-2xl font-bold">{nodes.filter((n) => n.status === 'degraded').length}</span>
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2"><CardTitle className="text-sm font-medium">Down</CardTitle></CardHeader>
          <CardContent>
            <div className="flex items-center gap-2">
              <XCircle className="h-5 w-5 text-destructive" />
              <span className="text-2xl font-bold">{nodes.filter((n) => n.status === 'down').length}</span>
            </div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Node Details</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {nodes.map((node) => (
            <div key={node.id} className="rounded-lg border p-4">
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center gap-3">
                  <div className={`h-3 w-3 rounded-full ${node.status === 'up' ? 'bg-emerald-500' : node.status === 'degraded' ? 'bg-amber-500' : 'bg-destructive'}`} />
                  <div>
                    <span className="font-medium font-mono text-sm">{node.name}</span>
                    <Badge variant="secondary" className="ml-2 text-xs">{node.type}</Badge>
                    <Badge variant="outline" className="ml-1 text-xs">{node.region}</Badge>
                  </div>
                </div>
                <span className="text-xs text-muted-foreground">v{node.version}</span>
              </div>
              <div className="grid grid-cols-4 gap-4">
                <div>
                  <span className="text-xs text-muted-foreground">CPU</span>
                  <Progress value={node.cpu} className={`h-2 mt-1 ${node.cpu > 80 ? '[&>div]:bg-destructive' : node.cpu > 60 ? '[&>div]:bg-amber-500' : ''}`} />
                  <span className="text-xs">{node.cpu}%</span>
                </div>
                <div>
                  <span className="text-xs text-muted-foreground">Memory</span>
                  <Progress value={node.memory} className={`h-2 mt-1 ${node.memory > 80 ? '[&>div]:bg-destructive' : node.memory > 60 ? '[&>div]:bg-amber-500' : ''}`} />
                  <span className="text-xs">{node.memory}%</span>
                </div>
                <div>
                  <span className="text-xs text-muted-foreground">Response</span>
                  <p className="text-sm font-medium">{node.responseTime}ms</p>
                </div>
                <div>
                  <span className="text-xs text-muted-foreground">Last Seen</span>
                  <p className="text-sm">{formatDate(node.lastSeen, 'relative')}</p>
                </div>
              </div>
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}
