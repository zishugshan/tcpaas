'use client';

import { useState, useEffect, useCallback } from 'react';
import { Search, ShoppingCart, Globe, MessageSquare, Phone, Smartphone, Check, Loader2 } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { formatCurrency } from '@/lib/utils';
import { API_ENDPOINTS } from '@/lib/constants';
import { apiPost } from '@/lib/api-client';
import { useRouter } from 'next/navigation';
import toast from 'react-hot-toast';
import type { AvailableNumber } from '@/types';

interface SearchResponse {
  numbers: Array<{
    id?: string;
    phoneNumber: string;
    formattedNumber: string | null;
    countryCode: string | null;
    region: string | null;
    numberType: string | null;
    monthlyPrice: number;
    setupPrice: number;
    capabilities: string[];
    smsEnabled: boolean | null;
    voiceEnabled: boolean | null;
    mmsEnabled: boolean | null;
    tollFree: boolean | null;
    locality: string | null;
  }>;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

interface OrderResponse {
  id: string;
  orderReference: string;
  status: string;
  phoneNumbers: string[];
}

const COUNTRY_MAP: Record<string, string> = {
  US: 'United States',
  CA: 'Canada',
  GB: 'United Kingdom',
  AU: 'Australia',
};

function toAvailableNumber(api: SearchResponse['numbers'][0]): AvailableNumber {
  const type = api.tollFree ? 'toll-free' : api.numberType === 'mobile' ? 'mobile' : 'local';
  return {
    number: api.phoneNumber,
    formattedNumber: api.formattedNumber || api.phoneNumber,
    country: api.countryCode || '',
    region: api.region || api.locality || '',
    type: type as AvailableNumber['type'],
    capabilities: {
      sms: api.smsEnabled ?? api.capabilities.includes('SMS'),
      voice: api.voiceEnabled ?? api.capabilities.includes('VOICE'),
      mms: api.mmsEnabled ?? api.capabilities.includes('MMS'),
    },
    monthlyCost: api.monthlyPrice,
    setupCost: api.setupPrice,
  };
}

export default function BuyNumbersPage() {
  const router = useRouter();
  const [search, setSearch] = useState('');
  const [selected, setSelected] = useState<string[]>([]);
  const [country, setCountry] = useState('1');
  const [available, setAvailable] = useState<AvailableNumber[]>([]);
  const [loading, setLoading] = useState(false);
  const [purchasing, setPurchasing] = useState(false);

  const searchNumbers = useCallback(async (countryCode: string) => {
    setLoading(true);
    try {
      const data = await apiPost<SearchResponse>(API_ENDPOINTS.NUMBERS.AVAILABLE, {
        countryCode,
        page: 0,
        size: 50,
      });
      setAvailable((data.numbers || []).map(toAvailableNumber));
    } catch (e) {
      setAvailable([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    searchNumbers(country);
  }, [country, searchNumbers]);

  const filtered = available.filter((n) =>
    n.formattedNumber.includes(search) || n.region.toLowerCase().includes(search.toLowerCase())
  );

  const toggleSelect = (number: string) => {
    setSelected((prev) => prev.includes(number) ? prev.filter((n) => n !== number) : [...prev, number]);
  };

  const totalCost = selected.reduce((sum, num) => {
    const n = available.find((a) => a.number === num);
    return sum + (n?.monthlyCost || 0) + (n?.setupCost || 0);
  }, 0);

  const handlePurchase = async () => {
    if (selected.length === 0) return;
    setPurchasing(true);
    try {
      const result = await apiPost<OrderResponse>(API_ENDPOINTS.NUMBERS.BUY, {
        phoneNumbers: selected,
      });
      toast.success(`Purchased ${selected.length} number(s) — Order: ${result.orderReference}`);
      setSelected([]);
      router.refresh();
    } catch (e: unknown) {
      const msg = e instanceof Error ? e.message : 'Purchase failed';
      toast.error(msg);
    } finally {
      setPurchasing(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Buy Phone Numbers"
        description="Search and purchase available phone numbers"
      >
        <div className="flex items-center gap-2">
          <span className="text-sm text-muted-foreground">{selected.length} selected</span>
          <Button disabled={selected.length === 0 || purchasing} onClick={handlePurchase}>
            {purchasing ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <ShoppingCart className="mr-2 h-4 w-4" />
            )}
            Purchase ({formatCurrency(totalCost)})
          </Button>
        </div>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search by number or region..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
            <Select value={country} onValueChange={setCountry}>
              <SelectTrigger className="w-32">
                <Globe className="mr-2 h-4 w-4" />
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="1">United States</SelectItem>
                <SelectItem value="1">Canada</SelectItem>
                <SelectItem value="44">United Kingdom</SelectItem>
                <SelectItem value="61">Australia</SelectItem>
                <SelectItem value="91">India</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="flex items-center justify-center py-12">
              <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
            </div>
          ) : filtered.length === 0 ? (
            <div className="py-8 text-center text-muted-foreground">
              No available numbers found for this country.
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="w-12"></TableHead>
                  <TableHead>Number</TableHead>
                  <TableHead>Region</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Capabilities</TableHead>
                  <TableHead>Monthly</TableHead>
                  <TableHead>Setup</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filtered.map((num) => (
                  <TableRow key={num.number} className={selected.includes(num.number) ? 'bg-accent' : ''}>
                    <TableCell>
                      <Button
                        variant="ghost"
                        size="icon"
                        onClick={() => toggleSelect(num.number)}
                        className={selected.includes(num.number) ? 'text-primary' : ''}
                      >
                        {selected.includes(num.number) ? <Check className="h-4 w-4" /> : <div className="h-4 w-4 rounded border" />}
                      </Button>
                    </TableCell>
                    <TableCell className="font-mono text-sm font-medium">{num.formattedNumber}</TableCell>
                    <TableCell>{num.region}</TableCell>
                    <TableCell className="capitalize">
                      <Badge variant="secondary">{num.type}</Badge>
                    </TableCell>
                    <TableCell>
                      <div className="flex gap-1">
                        {num.capabilities.sms && <MessageSquare className="h-4 w-4 text-blue-500" />}
                        {num.capabilities.voice && <Phone className="h-4 w-4 text-green-500" />}
                        {num.capabilities.mms && <Smartphone className="h-4 w-4 text-purple-500" />}
                      </div>
                    </TableCell>
                    <TableCell>{formatCurrency(num.monthlyCost)}</TableCell>
                    <TableCell>{num.setupCost > 0 ? formatCurrency(num.setupCost) : 'Free'}</TableCell>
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
