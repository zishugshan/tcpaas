'use client';

import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Send, Loader2, Eye, EyeOff, MessageSquare, Smartphone, CheckCircle2, XCircle, Plus } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Switch } from '@/components/ui/switch';
import { Badge } from '@/components/ui/badge';
import { Separator } from '@/components/ui/separator';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { API_ENDPOINTS } from '@/lib/constants';
import { apiGet, apiPost } from '@/lib/api-client';

const smsSchema = z.object({
  from: z.string().min(1, 'Sender ID is required'),
  to: z.string().min(1, 'Recipient is required').regex(/^\+?[1-9]\d{6,14}$/, 'Must be a valid E.164 number (e.g. +919990000000)'),
  body: z.string().min(1, 'Message is required').max(5000, 'Message too long'),
});

type SMSForm = z.infer<typeof smsSchema>;

interface PhoneNumber {
  id: string;
  phoneNumber: string;
  formattedNumber: string;
  smsEnabled: boolean;
  status: string;
}

interface SendSmsResponse {
  messageId: string;
  correlationId?: string;
  status: string;
  segmentCount: number;
  cost: number;
  currency: string;
  providerName?: string;
  createdAt: string;
}

const templates = [
  { id: '1', name: 'Welcome Message', body: 'Welcome to our service! We are excited to have you on board.' },
  { id: '2', name: 'OTP Verification', body: 'Your verification code is: {{code}}. It expires in 10 minutes.' },
  { id: '3', name: 'Order Confirmation', body: 'Your order #{{order_id}} has been confirmed. Total: {{amount}}.' },
];

export default function SendSMSPage() {
  const [isLoading, setIsLoading] = useState(false);
  const [selectedTemplate, setSelectedTemplate] = useState<string | null>(null);
  const [preview, setPreview] = useState(false);
  const [result, setResult] = useState<{ success: boolean; message: string } | null>(null);
  const [numbers, setNumbers] = useState<PhoneNumber[]>([]);
  const [customSender, setCustomSender] = useState(false);
  const [customSenderValue, setCustomSenderValue] = useState('');

  useEffect(() => {
    apiGet<PhoneNumber[]>(API_ENDPOINTS.NUMBERS.LIST)
      .then((data) => setNumbers(data.filter((n) => n.smsEnabled && n.status === 'ACTIVE')))
      .catch(() => {});
  }, []);

  const {
    register,
    handleSubmit,
    setValue,
    watch,
    reset,
    formState: { errors },
  } = useForm<SMSForm>({
    resolver: zodResolver(smsSchema),
  });

  const body = watch('body');
  const segments = Math.ceil((body?.length || 0) / 160) || 1;

  const selectTemplate = (id: string) => {
    const tmpl = templates.find((t) => t.id === id);
    if (tmpl) {
      setValue('body', tmpl.body);
      setSelectedTemplate(id);
      setResult(null);
    }
  };

  const onSubmit = async (data: SMSForm) => {
    setIsLoading(true);
    setResult(null);
    try {
      const response = await apiPost<SendSmsResponse>(API_ENDPOINTS.SMS.SEND, data);
      setResult({
        success: true,
        message: `Message sent! ID: ${response.messageId}, Segments: ${response.segmentCount}, Cost: ${response.cost} ${response.currency}`,
      });
      reset();
      setSelectedTemplate(null);
    } catch (e: unknown) {
      const msg = e instanceof Error ? e.message : 'Failed to send message';
      setResult({ success: false, message: msg });
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader title="Send SMS" description="Compose and send SMS messages" />

      <div className="grid gap-6 lg:grid-cols-5">
        <div className="lg:col-span-3 space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>Compose Message</CardTitle>
              <CardDescription>Fill in the details to send an SMS</CardDescription>
            </CardHeader>
            <CardContent>
              <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
                <div className="grid grid-cols-2 gap-4">
                  <div className="space-y-2">
                    <Label htmlFor="from">Sender ID</Label>
                    {customSender ? (
                      <div className="flex gap-2">
                        <Input
                          placeholder="MyCompany"
                          value={customSenderValue}
                          onChange={(e) => { setCustomSenderValue(e.target.value); setValue('from', e.target.value); setResult(null); }}
                        />
                        <Button type="button" variant="outline" size="sm" onClick={() => { setCustomSender(false); setCustomSenderValue(''); setValue('from', ''); }}>
                          Numbers
                        </Button>
                      </div>
                    ) : (
                      <Select onValueChange={(v) => { if (v === '__custom__') { setCustomSender(true); setValue('from', ''); } else { setValue('from', v); } setResult(null); }}>
                        <SelectTrigger>
                          <SelectValue placeholder="Select sender" />
                        </SelectTrigger>
                        <SelectContent>
                          {numbers.map((n) => (
                            <SelectItem key={n.id} value={n.phoneNumber}>{n.formattedNumber}</SelectItem>
                          ))}
                          <SelectItem value="__custom__">
                            <div className="flex items-center gap-2">
                              <Plus className="h-3 w-3" /> Custom Alphanumeric
                            </div>
                          </SelectItem>
                        </SelectContent>
                      </Select>
                    )}
                    {errors.from && <p className="text-sm text-destructive">{errors.from.message}</p>}
                  </div>
                  <div className="space-y-2">
                    <Label htmlFor="to">Recipient</Label>
                    <Input id="to" placeholder="+919990000000" {...register('to', { onChange: () => setResult(null) })} />
                    {errors.to && <p className="text-sm text-destructive">{errors.to.message}</p>}
                  </div>
                </div>

                <div className="space-y-2">
                  <div className="flex items-center justify-between">
                    <Label htmlFor="body">Message</Label>
                    <span className="text-xs text-muted-foreground">
                      {body?.length || 0} / 5000 chars • {segments} segment{segments > 1 ? 's' : ''}
                    </span>
                  </div>
                  <Textarea
                    id="body"
                    placeholder="Type your message here..."
                    className="min-h-[150px]"
                    {...register('body', { onChange: () => setResult(null) })}
                  />
                  {errors.body && <p className="text-sm text-destructive">{errors.body.message}</p>}
                </div>

                <div className="flex items-center gap-2">
                  <Switch id="unicode" />
                  <Label htmlFor="unicode">Unicode (supports emoji & special chars)</Label>
                </div>

                <Separator />

                {result && (
                  <Alert variant={result.success ? 'default' : 'destructive'}>
                    <div className="flex items-center gap-2">
                      {result.success ? <CheckCircle2 className="h-4 w-4 text-green-500" /> : <XCircle className="h-4 w-4" />}
                      <AlertDescription>{result.message}</AlertDescription>
                    </div>
                  </Alert>
                )}

                <div className="flex items-center gap-3">
                  <Button type="submit" disabled={isLoading}>
                    {isLoading ? <Loader2 className="mr-2 h-4 w-4 animate-spin" /> : <Send className="mr-2 h-4 w-4" />}
                    {isLoading ? 'Sending...' : 'Send Message'}
                  </Button>
                  <Button type="button" variant="outline" onClick={() => setPreview(!preview)}>
                    {preview ? <EyeOff className="mr-2 h-4 w-4" /> : <Eye className="mr-2 h-4 w-4" />}
                    {preview ? 'Hide' : 'Preview'}
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        </div>

        <div className="lg:col-span-2 space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>Templates</CardTitle>
              <CardDescription>Select a template to get started</CardDescription>
            </CardHeader>
            <CardContent className="space-y-2">
              {templates.map((tmpl) => (
                <button
                  key={tmpl.id}
                  onClick={() => selectTemplate(tmpl.id)}
                  className={`w-full text-left rounded-lg border p-3 transition-colors hover:bg-accent ${selectedTemplate === tmpl.id ? 'border-primary bg-accent' : ''}`}
                >
                  <p className="text-sm font-medium">{tmpl.name}</p>
                  <p className="text-xs text-muted-foreground mt-1 truncate">{tmpl.body}</p>
                </button>
              ))}
            </CardContent>
          </Card>

          {preview && body && (
            <Card>
              <CardHeader>
                <CardTitle className="text-sm">Message Preview</CardTitle>
              </CardHeader>
              <CardContent>
                <div className="rounded-lg bg-muted p-4">
                  <div className="flex items-center gap-2 mb-2">
                    <Smartphone className="h-4 w-4 text-primary" />
                    <span className="text-xs text-muted-foreground">Incoming message</span>
                  </div>
                  <p className="text-sm">{body}</p>
                </div>
              </CardContent>
            </Card>
          )}
        </div>
      </div>
    </div>
  );
}
