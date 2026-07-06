'use client';

import { useState } from 'react';
import { Search, Filter, Ban, CheckCircle2, MoreHorizontal } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { formatDate } from '@/lib/utils';

const subscribers = Array.from({ length: 20 }, (_, i) => ({
  id: `sub_${i}`,
  name: `User ${i + 1}`,
  email: `user${i + 1}@company.com`,
  organization: `Company ${String.fromCharCode(65 + (i % 5))}`,
  plan: ['free', 'starter', 'business', 'enterprise'][Math.floor(Math.random() * 4)]!,
  status: Math.random() > 0.85 ? 'suspended' : 'active',
  smsSent: Math.floor(Math.random() * 50000),
  voiceMinutes: Math.floor(Math.random() * 10000),
  spend: parseFloat((Math.random() * 1000).toFixed(2)),
  createdAt: new Date(Date.now() - Math.random() * 365 * 86400000).toISOString(),
}));

export default function AdminSubscribersPage() {
  const [search, setSearch] = useState('');
  const [planFilter, setPlanFilter] = useState('all');

  const filtered = subscribers.filter((s) => {
    const matchesSearch = s.name.toLowerCase().includes(search.toLowerCase()) || s.email.toLowerCase().includes(search.toLowerCase());
    const matchesPlan = planFilter === 'all' || s.plan === planFilter;
    return matchesSearch && matchesPlan;
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Subscribers" description="Manage platform subscribers" />

      <Card>
        <CardHeader>
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search by name or email..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
            <Select value={planFilter} onValueChange={setPlanFilter}>
              <SelectTrigger className="w-32">
                <Filter className="mr-2 h-4 w-4" />
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Plans</SelectItem>
                <SelectItem value="free">Free</SelectItem>
                <SelectItem value="starter">Starter</SelectItem>
                <SelectItem value="business">Business</SelectItem>
                <SelectItem value="enterprise">Enterprise</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Email</TableHead>
                <TableHead>Organization</TableHead>
                <TableHead>Plan</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>SMS</TableHead>
                <TableHead>Voice</TableHead>
                <TableHead>Spend</TableHead>
                <TableHead>Created</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((sub) => (
                <TableRow key={sub.id}>
                  <TableCell className="font-medium">{sub.name}</TableCell>
                  <TableCell className="text-muted-foreground">{sub.email}</TableCell>
                  <TableCell>{sub.organization}</TableCell>
                  <TableCell className="capitalize"><Badge variant="secondary">{sub.plan}</Badge></TableCell>
                  <TableCell>
                    <Badge variant={sub.status === 'active' ? 'success' : 'destructive'}>
                      {sub.status === 'active' ? <CheckCircle2 className="mr-1 h-3 w-3" /> : <Ban className="mr-1 h-3 w-3" />}
                      {sub.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{sub.smsSent.toLocaleString()}</TableCell>
                  <TableCell>{sub.voiceMinutes.toLocaleString()}</TableCell>
                  <TableCell>${sub.spend.toFixed(2)}</TableCell>
                  <TableCell className="text-muted-foreground text-sm">{formatDate(sub.createdAt)}</TableCell>
                  <TableCell className="text-right">
                    <Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button>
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
