'use client';

import { useState } from 'react';
import { Plus, Search, Play, Pause, Trash2, BarChart3 } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Progress } from '@/components/ui/progress';

const campaigns = [
  { id: '1', name: 'Summer Sale 2024', status: 'completed', type: 'promotional', sent: 12450, delivered: 12380, failed: 70, progress: 100, date: '2024-01-15' },
  { id: '2', name: 'Welcome Series v2', status: 'sending', type: 'transactional', sent: 3420, delivered: 3400, failed: 20, progress: 45, date: '2024-01-14' },
  { id: '3', name: 'Holiday Greetings', status: 'draft', type: 'promotional', sent: 0, delivered: 0, failed: 0, progress: 0, date: '2024-01-13' },
  { id: '4', name: 'Password Reset Alert', status: 'scheduled', type: 'transactional', sent: 0, delivered: 0, failed: 0, progress: 0, date: '2024-01-20' },
  { id: '5', name: 'Black Friday Campaign', status: 'paused', type: 'promotional', sent: 8900, delivered: 8850, failed: 50, progress: 60, date: '2024-01-10' },
];

export default function CampaignsPage() {
  const [search, setSearch] = useState('');

  const filtered = campaigns.filter((c) => c.name.toLowerCase().includes(search.toLowerCase()));

  return (
    <div className="space-y-6">
      <PageHeader title="SMS Campaigns" description="Manage bulk SMS campaigns">
        <Dialog>
          <DialogTrigger asChild>
            <Button><Plus className="mr-2 h-4 w-4" /> New Campaign</Button>
          </DialogTrigger>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>New Campaign</DialogTitle>
              <DialogDescription>Create a new SMS campaign</DialogDescription>
            </DialogHeader>
            <div className="space-y-4">
              <div className="space-y-2">
                <Label>Campaign Name</Label>
                <Input placeholder="e.g., Summer Sale" />
              </div>
              <div className="space-y-2">
                <Label>Type</Label>
                <Select>
                  <SelectTrigger><SelectValue placeholder="Select type" /></SelectTrigger>
                  <SelectContent>
                    <SelectItem value="promotional">Promotional</SelectItem>
                    <SelectItem value="transactional">Transactional</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label>Template</Label>
                <Select>
                  <SelectTrigger><SelectValue placeholder="Select template" /></SelectTrigger>
                  <SelectContent>
                    <SelectItem value="1">Welcome Message</SelectItem>
                    <SelectItem value="2">OTP Verification</SelectItem>
                    <SelectItem value="3">Order Confirmation</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>
            <DialogFooter>
              <Button variant="outline">Cancel</Button>
              <Button>Create Campaign</Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="relative max-w-sm">
            <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
            <Input placeholder="Search campaigns..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Sent / Failed</TableHead>
                <TableHead>Progress</TableHead>
                <TableHead>Date</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((c) => (
                <TableRow key={c.id}>
                  <TableCell className="font-medium">{c.name}</TableCell>
                  <TableCell className="capitalize">{c.type}</TableCell>
                  <TableCell>
                    <Badge variant={c.status === 'completed' ? 'success' : c.status === 'sending' ? 'info' : c.status === 'draft' ? 'secondary' : c.status === 'paused' ? 'warning' : 'outline'}>
                      {c.status}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <span className="font-medium">{c.delivered.toLocaleString()}</span>
                    {c.failed > 0 && <span className="text-destructive ml-1">({c.failed})</span>}
                  </TableCell>
                  <TableCell>
                    <div className="flex items-center gap-2">
                      <Progress value={c.progress} className="h-2 w-20" />
                      <span className="text-xs text-muted-foreground">{c.progress}%</span>
                    </div>
                  </TableCell>
                  <TableCell className="text-muted-foreground">{c.date}</TableCell>
                  <TableCell>
                    <div className="flex justify-end gap-1">
                      {c.status === 'paused' && <Button variant="ghost" size="icon"><Play className="h-4 w-4" /></Button>}
                      {c.status === 'sending' && <Button variant="ghost" size="icon"><Pause className="h-4 w-4" /></Button>}
                      <Button variant="ghost" size="icon"><BarChart3 className="h-4 w-4" /></Button>
                      <Button variant="ghost" size="icon" className="text-destructive"><Trash2 className="h-4 w-4" /></Button>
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
