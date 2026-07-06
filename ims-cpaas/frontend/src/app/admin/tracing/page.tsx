'use client';

import { useState } from 'react';
import { Search, ChevronRight, Clock, CheckCircle2, XCircle, ArrowRight, Filter } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Separator } from '@/components/ui/separator';

interface TraceItem {
  traceId: string;
  service: string;
  operation: string;
  duration: number;
  status: 'ok' | 'error';
  startTime: string;
  spans: number;
}

const traces: TraceItem[] = Array.from({ length: 15 }, (_, i) => ({
  traceId: `trace_${Math.random().toString(36).substring(2, 10)}`,
  service: ['api-gateway', 'smsc', 'mgw', 'sbc', 'hss'][Math.floor(Math.random() * 5)]!,
  operation: ['sendMessage', 'makeCall', 'registerSubscriber', 'processCDR', 'routeCall'][Math.floor(Math.random() * 5)]!,
  duration: Math.floor(Math.random() * 500) + 5,
  status: Math.random() > 0.85 ? 'error' : 'ok',
  startTime: new Date(Date.now() - Math.random() * 3600000).toISOString(),
  spans: Math.floor(Math.random() * 8) + 2,
}));

export default function TracingPage() {
  const [search, setSearch] = useState('');
  const [selectedTrace, setSelectedTrace] = useState<TraceItem | null>(null);

  const filtered = traces.filter((t) => t.traceId.includes(search) || t.operation.includes(search) || t.service.includes(search));

  if (selectedTrace) {
    return (
      <div className="space-y-6">
        <div className="flex items-center gap-2">
          <Button variant="ghost" size="sm" onClick={() => setSelectedTrace(null)}>
            <ChevronRight className="h-4 w-4 rotate-180 mr-1" /> Back
          </Button>
        </div>

        <div>
          <h2 className="text-lg font-semibold">Trace Details</h2>
          <p className="text-sm text-muted-foreground font-mono">{selectedTrace.traceId}</p>
        </div>

        <div className="grid gap-4 md:grid-cols-4">
          <Card><CardHeader className="pb-2"><CardTitle className="text-xs font-medium">Service</CardTitle></CardHeader><CardContent><p className="text-lg font-bold">{selectedTrace.service}</p></CardContent></Card>
          <Card><CardHeader className="pb-2"><CardTitle className="text-xs font-medium">Operation</CardTitle></CardHeader><CardContent><p className="text-lg font-bold">{selectedTrace.operation}</p></CardContent></Card>
          <Card><CardHeader className="pb-2"><CardTitle className="text-xs font-medium">Duration</CardTitle></CardHeader><CardContent><p className="text-lg font-bold">{selectedTrace.duration}ms</p></CardContent></Card>
          <Card><CardHeader className="pb-2"><CardTitle className="text-xs font-medium">Spans</CardTitle></CardHeader><CardContent><p className="text-lg font-bold">{selectedTrace.spans}</p></CardContent></Card>
        </div>

        <Card>
          <CardHeader><CardTitle>Span Timeline</CardTitle></CardHeader>
          <CardContent className="space-y-3">
            {Array.from({ length: selectedTrace.spans }).map((_, i) => {
              const spanDuration = Math.floor(selectedTrace.duration / selectedTrace.spans) + Math.floor(Math.random() * 20);
              const offset = Array.from({ length: i }, (_, j) => Math.floor(selectedTrace.duration / selectedTrace.spans * j)).reduce((a, b) => a + b, 0);
              return (
                <div key={i} className="relative">
                  <div className="flex items-center gap-4">
                    <div className="w-24 text-right">
                      <span className="text-xs text-muted-foreground font-mono">{offset}ms</span>
                    </div>
                    <div className="flex-1 relative h-8">
                      <div
                        className="absolute top-1/2 -translate-y-1/2 h-6 rounded bg-primary/20 border border-primary/30 flex items-center px-2"
                        style={{ left: `${(offset / selectedTrace.duration) * 100}%`, width: `${(spanDuration / selectedTrace.duration) * 100}%` }}
                      >
                        <span className="text-xs truncate">span-{i + 1}</span>
                      </div>
                    </div>
                    <div className="w-16 text-right">
                      <span className="text-xs font-mono">{spanDuration}ms</span>
                    </div>
                  </div>
                </div>
              );
            })}
          </CardContent>
        </Card>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Distributed Tracing" description="Trace transactions across services">
        <Button variant="outline" size="sm">Export</Button>
      </PageHeader>

      <Card>
        <CardHeader>
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input placeholder="Search by Trace ID..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
            <Select defaultValue="all">
              <SelectTrigger className="w-32"><Filter className="mr-2 h-4 w-4" /><SelectValue /></SelectTrigger>
              <SelectContent>
                <SelectItem value="all">All Services</SelectItem>
                <SelectItem value="api-gateway">API Gateway</SelectItem>
                <SelectItem value="smsc">SMSC</SelectItem>
                <SelectItem value="mgw">MGW</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          {filtered.map((trace) => (
            <button
              key={trace.traceId}
              onClick={() => setSelectedTrace(trace)}
              className="w-full text-left rounded-lg border p-4 mb-2 hover:bg-accent transition-colors"
            >
              <div className="flex items-center justify-between">
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-sm">{trace.traceId}</span>
                    {trace.status === 'ok' ? (
                      <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                    ) : (
                      <XCircle className="h-4 w-4 text-destructive" />
                    )}
                  </div>
                  <div className="flex items-center gap-2 mt-1">
                    <Badge variant="secondary" className="text-xs">{trace.service}</Badge>
                    <span className="text-xs text-muted-foreground">{trace.operation}</span>
                    <span className="text-xs text-muted-foreground">{trace.spans} spans</span>
                  </div>
                </div>
                <div className="flex items-center gap-4 ml-4">
                  <div className="text-right">
                    <p className="text-sm font-mono">{trace.duration}ms</p>
                    <p className="text-xs text-muted-foreground">{new Date(trace.startTime).toLocaleTimeString()}</p>
                  </div>
                  <ChevronRight className="h-4 w-4 text-muted-foreground" />
                </div>
              </div>
            </button>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}
