'use client';

import { useState } from 'react';
import { Plus, Search, RefreshCw, Globe, Wifi, WifiOff } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { formatDate } from '@/lib/utils';
import type { SIPTrunk } from '@/types';

const trunks: SIPTrunk[] = [
  { id: '1', name: 'Primary SIP Trunk', host: 'sip.imscloud.com', port: 5060, protocol: 'tls', codecs: ['PCMA', 'PCMU', 'G729'], ipWhitelist: ['203.0.113.0/24'], terminationUri: 'sip:terminate@imscloud.com', originationUri: 'sip:originate@imscloud.com', status: 'active', inbound: true, outbound: true, concurrentCalls: 25, maxConcurrentCalls: 100, createdAt: '2024-01-01' },
  { id: '2', name: 'Backup SIP Trunk', host: 'backup.imscloud.com', port: 5060, protocol: 'tcp', codecs: ['PCMA', 'PCMU'], ipWhitelist: ['203.0.113.0/24'], terminationUri: 'sip:terminate@backup.imscloud.com', originationUri: 'sip:originate@backup.imscloud.com', status: 'inactive', inbound: true, outbound: true, concurrentCalls: 0, maxConcurrentCalls: 50, createdAt: '2024-01-01' },
  { id: '3', name: 'Fax Trunk', host: 'fax.imscloud.com', port: 5060, protocol: 'udp', codecs: ['PCMU'], ipWhitelist: ['198.51.100.0/24'], terminationUri: 'sip:fax@imscloud.com', originationUri: 'sip:originate@fax.imscloud.com', status: 'active', inbound: false, outbound: true, concurrentCalls: 2, maxConcurrentCalls: 10, createdAt: '2024-01-05' },
];

export default function SIPTrunkingPage() {
  const [search, setSearch] = useState('');

  const filtered = trunks.filter((t) => t.name.toLowerCase().includes(search.toLowerCase()));

  return (
    <div className="space-y-6">
      <PageHeader title="SIP Trunking" description="Manage your SIP trunk connections">
        <Button variant="outline" size="sm"><RefreshCw className="mr-2 h-4 w-4" /> Refresh</Button>
        <Dialog>
          <DialogTrigger asChild>
            <Button><Plus className="mr-2 h-4 w-4" /> Add Trunk</Button>
          </DialogTrigger>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Add SIP Trunk</DialogTitle>
              <DialogDescription>Configure a new SIP trunk connection</DialogDescription>
            </DialogHeader>
            <div className="space-y-4">
              <div className="space-y-2">
                <Label>Name</Label>
                <Input placeholder="My SIP Trunk" />
              </div>
              <div className="space-y-2">
                <Label>Host</Label>
                <Input placeholder="sip.provider.com" />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-2">
                  <Label>Port</Label>
                  <Input type="number" defaultValue={5060} />
                </div>
                <div className="space-y-2">
                  <Label>Protocol</Label>
                  <select className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm">
                    <option>UDP</option>
                    <option>TCP</option>
                    <option>TLS</option>
                  </select>
                </div>
              </div>
              <div className="flex items-center gap-2">
                <Switch id="inbound" defaultChecked />
                <Label htmlFor="inbound">Inbound calls</Label>
              </div>
              <div className="flex items-center gap-2">
                <Switch id="outbound" defaultChecked />
                <Label htmlFor="outbound">Outbound calls</Label>
              </div>
            </div>
            <DialogFooter>
              <Button variant="outline">Cancel</Button>
              <Button>Create Trunk</Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="relative max-w-sm">
            <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
            <Input placeholder="Search trunks..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Host</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Protocol</TableHead>
                <TableHead>Inbound</TableHead>
                <TableHead>Outbound</TableHead>
                <TableHead>Concurrent Calls</TableHead>
                <TableHead>Created</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((trunk) => (
                <TableRow key={trunk.id}>
                  <TableCell className="font-medium">{trunk.name}</TableCell>
                  <TableCell className="font-mono text-sm">{trunk.host}:{trunk.port}</TableCell>
                  <TableCell>
                    <Badge variant={trunk.status === 'active' ? 'success' : trunk.status === 'inactive' ? 'secondary' : 'destructive'}>
                      {trunk.status === 'active' ? <Wifi className="mr-1 h-3 w-3" /> : <WifiOff className="mr-1 h-3 w-3" />}
                      {trunk.status}
                    </Badge>
                  </TableCell>
                  <TableCell className="uppercase text-xs font-mono">{trunk.protocol}</TableCell>
                  <TableCell>{trunk.inbound ? <Badge variant="success">Yes</Badge> : <Badge variant="secondary">No</Badge>}</TableCell>
                  <TableCell>{trunk.outbound ? <Badge variant="success">Yes</Badge> : <Badge variant="secondary">No</Badge>}</TableCell>
                  <TableCell>{trunk.concurrentCalls}/{trunk.maxConcurrentCalls}</TableCell>
                  <TableCell className="text-muted-foreground text-sm">{formatDate(trunk.createdAt)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}
