'use client';

import { useState } from 'react';
import { Plus, Search, Edit, Trash2, Copy, CheckCircle2, XCircle, Clock } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';
import { Textarea } from '@/components/ui/textarea';
import { Label } from '@/components/ui/label';

const templates = [
  { id: '1', name: 'Welcome Message', body: 'Welcome to our service! We are excited to have you on board.', category: 'Onboarding', status: 'approved', variables: [], updatedAt: '2024-01-10' },
  { id: '2', name: 'OTP Verification', body: 'Your verification code is: {{code}}. It expires in 10 minutes.', category: 'Authentication', status: 'approved', variables: ['code'], updatedAt: '2024-01-08' },
  { id: '3', name: 'Order Confirmation', body: 'Your order #{{order_id}} has been confirmed. Total: {{amount}}.', category: 'Transactional', status: 'pending', variables: ['order_id', 'amount'], updatedAt: '2024-01-05' },
  { id: '4', name: 'Promo Offer', body: 'Special offer just for you! Get {{discount}}% off your next purchase.', category: 'Marketing', status: 'rejected', variables: ['discount'], updatedAt: '2024-01-01' },
];

export default function TemplatesPage() {
  const [search, setSearch] = useState('');
  const [showCreate, setShowCreate] = useState(false);

  const filtered = templates.filter((t) => t.name.toLowerCase().includes(search.toLowerCase()));

  return (
    <div className="space-y-6">
      <PageHeader title="SMS Templates" description="Manage message templates">
        <Dialog open={showCreate} onOpenChange={setShowCreate}>
          <DialogTrigger asChild>
            <Button><Plus className="mr-2 h-4 w-4" /> Create Template</Button>
          </DialogTrigger>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Create Template</DialogTitle>
              <DialogDescription>Create a new SMS message template</DialogDescription>
            </DialogHeader>
            <div className="space-y-4">
              <div className="space-y-2">
                <Label>Template Name</Label>
                <Input placeholder="e.g., Order Confirmation" />
              </div>
              <div className="space-y-2">
                <Label>Category</Label>
                <Input placeholder="e.g., Transactional" />
              </div>
              <div className="space-y-2">
                <Label>Message Body</Label>
                <Textarea placeholder="Template content with {{variables}}" className="min-h-[120px]" />
                <p className="text-xs text-muted-foreground">Use {'{{variable_name}}'} for dynamic content</p>
              </div>
            </div>
            <DialogFooter>
              <Button variant="outline" onClick={() => setShowCreate(false)}>Cancel</Button>
              <Button onClick={() => setShowCreate(false)}>Create</Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="flex items-center gap-4">
            <div className="relative flex-1 max-w-sm">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search templates..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Category</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Variables</TableHead>
                <TableHead>Updated</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((tmpl) => (
                <TableRow key={tmpl.id}>
                  <TableCell className="font-medium">{tmpl.name}</TableCell>
                  <TableCell>{tmpl.category}</TableCell>
                  <TableCell>
                    <Badge variant={tmpl.status === 'approved' ? 'success' : tmpl.status === 'rejected' ? 'destructive' : 'warning'}>
                      {tmpl.status === 'approved' && <CheckCircle2 className="mr-1 h-3 w-3" />}
                      {tmpl.status === 'pending' && <Clock className="mr-1 h-3 w-3" />}
                      {tmpl.status === 'rejected' && <XCircle className="mr-1 h-3 w-3" />}
                      {tmpl.status}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div className="flex gap-1">
                      {tmpl.variables.length > 0 ? tmpl.variables.map((v) => (
                        <Badge key={v} variant="secondary" className="text-xs">{v}</Badge>
                      )) : <span className="text-muted-foreground text-sm">None</span>}
                    </div>
                  </TableCell>
                  <TableCell className="text-muted-foreground">{tmpl.updatedAt}</TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <Button variant="ghost" size="icon"><Edit className="h-4 w-4" /></Button>
                      <Button variant="ghost" size="icon"><Copy className="h-4 w-4" /></Button>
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
