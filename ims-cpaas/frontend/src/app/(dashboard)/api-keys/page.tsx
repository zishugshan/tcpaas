'use client';

import { useState } from 'react';
import { Plus, Copy, Trash2, Eye, EyeOff, Key, CheckCircle2, XCircle, Clock } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { formatDate, maskApiKey } from '@/lib/utils';
import { useToast } from '@/hooks/useToast';
import type { ApiKey as ApiKeyType } from '@/types';

const apiKeys: ApiKeyType[] = [
  { id: '1', name: 'Production SMS', key: 'sk_live_xxxxxx', maskedKey: 'sk_l****xx', projectId: 'proj_1', permissions: ['sms:send', 'sms:read', 'voice:call', 'voice:read', 'numbers:read'], lastUsed: new Date().toISOString(), createdAt: '2024-01-01', status: 'active' },
  { id: '2', name: 'Staging API', key: 'sk_test_xxxxxx', maskedKey: 'sk_t****xx', projectId: 'proj_2', permissions: ['sms:send', 'sms:read'], lastUsed: new Date(Date.now() - 86400000).toISOString(), createdAt: '2024-01-05', status: 'active' },
  { id: '3', name: 'Old Key - Deprecated', key: 'sk_live_xxxxxx', maskedKey: 'sk_l****xx', projectId: 'proj_1', permissions: ['sms:read'], createdAt: '2023-06-01', status: 'revoked' },
];

export default function ApiKeysPage() {
  const [showCreate, setShowCreate] = useState(false);
  const [newKey, setNewKey] = useState<string | null>(null);
  const { success, error: showError } = useToast();

  const copyToClipboard = (text: string) => {
    navigator.clipboard.writeText(text);
    success('Copied to clipboard');
  };

  const handleCreate = () => {
    setNewKey('sk_live_' + Array.from({ length: 32 }, () => Math.random().toString(36)[2]).join(''));
  };

  return (
    <div className="space-y-6">
      <PageHeader title="API Keys" description="Manage API keys for authentication">
        <Dialog open={showCreate} onOpenChange={(open) => { setShowCreate(open); if (!open) setNewKey(null); }}>
          <DialogTrigger asChild>
            <Button><Plus className="mr-2 h-4 w-4" /> Create API Key</Button>
          </DialogTrigger>
          <DialogContent>
            {newKey ? (
              <>
                <DialogHeader>
                  <DialogTitle>API Key Created</DialogTitle>
                  <DialogDescription>Copy this key now. You won&apos;t be able to see it again.</DialogDescription>
                </DialogHeader>
                <Alert variant="info">
                  <AlertDescription className="font-mono text-sm break-all select-all">{newKey}</AlertDescription>
                </Alert>
                <DialogFooter>
                  <Button onClick={() => { copyToClipboard(newKey); setShowCreate(false); setNewKey(null); }}>
                    <Copy className="mr-2 h-4 w-4" /> Copy & Close
                  </Button>
                </DialogFooter>
              </>
            ) : (
              <>
                <DialogHeader>
                  <DialogTitle>Create API Key</DialogTitle>
                  <DialogDescription>Create a new API key for programmatic access</DialogDescription>
                </DialogHeader>
                <div className="space-y-4">
                  <div className="space-y-2">
                    <Label>Key Name</Label>
                    <Input placeholder="e.g., Production SMS" />
                  </div>
                  <div className="space-y-2">
                    <Label>Project</Label>
                    <Select>
                      <SelectTrigger><SelectValue placeholder="Select project" /></SelectTrigger>
                      <SelectContent>
                        <SelectItem value="proj_1">Production</SelectItem>
                        <SelectItem value="proj_2">Staging</SelectItem>
                        <SelectItem value="proj_3">Development</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>
                  <div className="space-y-2">
                    <Label>Permissions</Label>
                    <div className="grid grid-cols-2 gap-2">
                      {['sms:send', 'sms:read', 'voice:call', 'voice:read', 'numbers:read', 'billing:read'].map((perm) => (
                        <label key={perm} className="flex items-center gap-2 text-sm">
                          <input type="checkbox" className="rounded border-gray-300" defaultChecked={perm === 'sms:send'} />
                          {perm}
                        </label>
                      ))}
                    </div>
                  </div>
                </div>
                <DialogFooter>
                  <Button variant="outline" onClick={() => setShowCreate(false)}>Cancel</Button>
                  <Button onClick={handleCreate}>Create Key</Button>
                </DialogFooter>
              </>
            )}
          </DialogContent>
        </Dialog>
      </PageHeader>

      <Card>
        <CardHeader>
          <CardTitle>Your API Keys</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Key</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Permissions</TableHead>
                <TableHead>Last Used</TableHead>
                <TableHead>Created</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {apiKeys.map((ak) => (
                <TableRow key={ak.id}>
                  <TableCell className="font-medium">{ak.name}</TableCell>
                  <TableCell className="font-mono text-sm">{maskApiKey(ak.maskedKey)}</TableCell>
                  <TableCell>
                    <Badge variant={ak.status === 'active' ? 'success' : ak.status === 'revoked' ? 'destructive' : 'warning'}>
                      {ak.status === 'active' ? <Key className="mr-1 h-3 w-3" /> : null}
                      {ak.status}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div className="flex gap-1 flex-wrap">
                      {ak.permissions.slice(0, 2).map((p) => (
                        <Badge key={p} variant="secondary" className="text-xs">{p}</Badge>
                      ))}
                      {ak.permissions.length > 2 && (
                        <Badge variant="secondary" className="text-xs">+{ak.permissions.length - 2}</Badge>
                      )}
                    </div>
                  </TableCell>
                  <TableCell className="text-muted-foreground text-sm">
                    {ak.lastUsed ? formatDate(ak.lastUsed, 'relative') : 'Never'}
                  </TableCell>
                  <TableCell className="text-muted-foreground text-sm">{formatDate(ak.createdAt)}</TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <Button variant="ghost" size="icon" onClick={() => copyToClipboard(ak.key)}>
                        <Copy className="h-4 w-4" />
                      </Button>
                      {ak.status === 'active' && (
                        <Button variant="ghost" size="icon" className="text-destructive">
                          <Trash2 className="h-4 w-4" />
                        </Button>
                      )}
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
