'use client';

import { useEffect, useState } from 'react';
import { Search, Globe, Plus, Trash2, MessageSquare, Phone, Smartphone, Loader2 } from 'lucide-react';
import Link from 'next/link';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { formatCurrency, formatDate } from '@/lib/utils';
import { ROUTES, API_ENDPOINTS } from '@/lib/constants';
import { apiGet } from '@/lib/api-client';
import type { PhoneNumber } from '@/types';

interface ApiPhoneNumber {
  id: string;
  phoneNumber: string;
  formattedNumber: string | null;
  countryCode: string | null;
  region: string | null;
  numberType: string | null;
  status: string;
  capabilities: string[];
  monthlyPrice: number;
  setupPrice: number;
  smsEnabled: boolean | null;
  voiceEnabled: boolean | null;
  mmsEnabled: boolean | null;
  tollFree: boolean | null;
  createdAt: string;
  projectId?: string;
}

function toPhoneNumber(api: ApiPhoneNumber): PhoneNumber {
  const type = api.tollFree ? 'toll-free' : api.numberType === 'mobile' ? 'mobile' : 'local';
  return {
    id: api.id,
    number: api.phoneNumber,
    formattedNumber: api.formattedNumber || api.phoneNumber,
    country: api.countryCode || '',
    region: api.region || '',
    type: type as PhoneNumber['type'],
    capabilities: {
      sms: api.smsEnabled ?? api.capabilities.includes('SMS'),
      voice: api.voiceEnabled ?? api.capabilities.includes('VOICE'),
      mms: api.mmsEnabled ?? api.capabilities.includes('MMS'),
    },
    monthlyCost: api.monthlyPrice,
    setupCost: api.setupPrice,
    status: api.status === 'ACTIVE' ? 'active' : api.status === 'RELEASED' ? 'released' : 'active',
    projectId: api.projectId,
    createdAt: api.createdAt,
  };
}

export default function NumbersPage() {
  const [search, setSearch] = useState('');
  const [numbers, setNumbers] = useState<PhoneNumber[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    apiGet<ApiPhoneNumber[]>(API_ENDPOINTS.NUMBERS.LIST, { page: 0, size: 100 })
      .then((data) => setNumbers((data || []).map(toPhoneNumber)))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  const filtered = numbers.filter((n) =>
    n.formattedNumber.includes(search) || n.region.toLowerCase().includes(search.toLowerCase())
  );

  const activeCount = numbers.filter((n) => n.status === 'active').length;
  const totalMonthly = numbers.reduce((s, n) => s + n.monthlyCost, 0);
  const countries = new Set(numbers.map((n) => n.country).filter(Boolean)).size;

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="space-y-6">
        <PageHeader title="Phone Numbers" description="Manage your phone number inventory">
          <Button asChild>
            <Link href={ROUTES.NUMBERS_BUY}><Plus className="mr-2 h-4 w-4" /> Buy Numbers</Link>
          </Button>
        </PageHeader>
        <Card>
          <CardContent className="py-8 text-center text-muted-foreground">
            Failed to load numbers: {error}
          </CardContent>
        </Card>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Phone Numbers" description="Manage your phone number inventory">
        <Button asChild>
          <Link href={ROUTES.NUMBERS_BUY}><Plus className="mr-2 h-4 w-4" /> Buy Numbers</Link>
        </Button>
      </PageHeader>

      <div className="grid gap-4 md:grid-cols-3">
        <Card>
          <CardHeader className="pb-2">
            <p className="text-sm font-medium text-muted-foreground">Active Numbers</p>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{activeCount}</div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <p className="text-sm font-medium text-muted-foreground">Monthly Cost</p>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{formatCurrency(totalMonthly)}</div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <p className="text-sm font-medium text-muted-foreground">Countries</p>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{countries}</div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <div className="relative max-w-sm">
            <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
            <Input placeholder="Search numbers..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
          </div>
        </CardHeader>
        <CardContent>
          {filtered.length === 0 ? (
            <div className="py-8 text-center text-muted-foreground">
              {numbers.length === 0 ? 'No numbers yet. Buy your first number!' : 'No numbers match your search.'}
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Number</TableHead>
                  <TableHead>Region</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Capabilities</TableHead>
                  <TableHead>Monthly Cost</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Added</TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filtered.map((num) => (
                  <TableRow key={num.id}>
                    <TableCell className="font-mono text-sm font-medium">{num.formattedNumber}</TableCell>
                    <TableCell>{num.region}</TableCell>
                    <TableCell className="capitalize">{num.type}</TableCell>
                    <TableCell>
                      <div className="flex gap-1">
                        {num.capabilities.sms && <MessageSquare className="h-4 w-4 text-blue-500" />}
                        {num.capabilities.voice && <Phone className="h-4 w-4 text-green-500" />}
                        {num.capabilities.mms && <Smartphone className="h-4 w-4 text-purple-500" />}
                      </div>
                    </TableCell>
                    <TableCell>{formatCurrency(num.monthlyCost)}/mo</TableCell>
                    <TableCell>
                      <Badge variant={num.status === 'active' ? 'success' : 'secondary'}>{num.status}</Badge>
                    </TableCell>
                    <TableCell className="text-muted-foreground text-sm">{formatDate(num.createdAt)}</TableCell>
                    <TableCell className="text-right">
                      <Button variant="ghost" size="icon" className="text-destructive"><Trash2 className="h-4 w-4" /></Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
