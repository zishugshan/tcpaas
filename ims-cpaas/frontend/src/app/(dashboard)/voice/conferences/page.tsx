'use client';

import { useState } from 'react';
import { Plus, Play, StopCircle, Users, Phone, Mic, MicOff } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { formatDate } from '@/lib/utils';
import type { Conference } from '@/types';

const conferences: Conference[] = [
  { id: '1', name: 'conf_abc123', friendlyName: 'Team Standup', status: 'in-progress', participantCount: 5, maxParticipants: 10, record: true, startedAt: new Date(Date.now() - 1800000).toISOString() },
  { id: '2', name: 'conf_def456', friendlyName: 'Client Meeting', status: 'in-progress', participantCount: 3, maxParticipants: 20, record: false, startedAt: new Date(Date.now() - 3600000).toISOString() },
  { id: '3', name: 'conf_ghi789', friendlyName: 'Sprint Review', status: 'completed', participantCount: 8, maxParticipants: 10, record: true, startedAt: new Date(Date.now() - 7200000).toISOString(), endedAt: new Date(Date.now() - 3600000).toISOString() },
];

export default function ConferencesPage() {
  const [showCreate, setShowCreate] = useState(false);

  return (
    <div className="space-y-6">
      <PageHeader title="Conferences" description="Manage audio conferences">
        <Dialog open={showCreate} onOpenChange={setShowCreate}>
          <DialogTrigger asChild>
            <Button><Plus className="mr-2 h-4 w-4" /> New Conference</Button>
          </DialogTrigger>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Create Conference</DialogTitle>
              <DialogDescription>Set up a new audio conference bridge</DialogDescription>
            </DialogHeader>
            <div className="space-y-4">
              <div className="space-y-2">
                <Label>Friendly Name</Label>
                <Input placeholder="Team Standup" />
              </div>
              <div className="space-y-2">
                <Label>Max Participants</Label>
                <Input type="number" defaultValue={10} />
              </div>
              <div className="flex items-center gap-2">
                <Switch id="record" />
                <Label htmlFor="record">Record conference</Label>
              </div>
            </div>
            <DialogFooter>
              <Button variant="outline" onClick={() => setShowCreate(false)}>Cancel</Button>
              <Button onClick={() => setShowCreate(false)}>Create</Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-3">
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm font-medium">Active Conferences</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">2</div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm font-medium">Total Participants</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">8</div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm font-medium">Today&apos;s Conferences</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">5</div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>All Conferences</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Participants</TableHead>
                <TableHead>Recording</TableHead>
                <TableHead>Started</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {conferences.map((conf) => (
                <TableRow key={conf.id}>
                  <TableCell>
                    <div>
                      <p className="font-medium">{conf.friendlyName}</p>
                      <p className="text-xs text-muted-foreground font-mono">{conf.name}</p>
                    </div>
                  </TableCell>
                  <TableCell>
                    <Badge variant={conf.status === 'in-progress' ? 'success' : conf.status === 'completed' ? 'secondary' : 'warning'}>
                      {conf.status === 'in-progress' ? <><Play className="mr-1 h-3 w-3" /> Live</> : conf.status}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div className="flex items-center gap-1">
                      <Users className="h-4 w-4 text-muted-foreground" />
                      {conf.participantCount}/{conf.maxParticipants}
                    </div>
                  </TableCell>
                  <TableCell>
                    <Badge variant={conf.record ? 'success' : 'secondary'}>{conf.record ? 'Yes' : 'No'}</Badge>
                  </TableCell>
                  <TableCell className="text-muted-foreground text-sm">{formatDate(conf.startedAt)}</TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      {conf.status === 'in-progress' && (
                        <Button variant="ghost" size="sm"><StopCircle className="h-4 w-4" /></Button>
                      )}
                      <Button variant="ghost" size="sm"><Users className="h-4 w-4" /></Button>
                    </div>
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
