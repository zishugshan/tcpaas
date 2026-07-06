'use client';

import { useState } from 'react';
import { ChevronDown, Copy, Check, MessageSquare, Phone, Globe, Key, Webhook, Code, ChevronRight } from 'lucide-react';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useToast } from '@/hooks/useToast';

interface Endpoint {
  method: 'GET' | 'POST' | 'PUT' | 'DELETE' | 'PATCH';
  path: string;
  title: string;
  description: string;
  auth: 'API Key' | 'Bearer';
  requestBody?: string;
  responseExample: string;
}

const endpoints: Record<string, Endpoint[]> = {
  SMS: [
    { method: 'POST', path: '/api/sms/send', title: 'Send SMS', description: 'Send an SMS message to one or more recipients', auth: 'API Key', requestBody: '{\n  "from": "+15551234567",\n  "to": ["+15559876543"],\n  "body": "Hello from IMS Cloud!",\n  "type": "transactional"\n}', responseExample: '{\n  "success": true,\n  "data": {\n    "id": "msg_abc123",\n    "status": "queued",\n    "segments": 1,\n    "cost": 0.0075\n  }\n}' },
    { method: 'GET', path: '/api/sms/logs', title: 'List SMS Logs', description: 'Retrieve SMS message logs with filtering', auth: 'API Key', responseExample: '{\n  "success": true,\n  "data": [...],\n  "meta": { "page": 1, "total": 100 }\n}' },
    { method: 'POST', path: '/api/sms/templates', title: 'Create Template', description: 'Create an SMS template for approval', auth: 'API Key', requestBody: '{\n  "name": "Welcome",\n  "body": "Welcome {{name}}!",\n  "category": "transactional"\n}', responseExample: '{\n  "success": true,\n  "data": { "id": "tmp_xyz", "status": "pending" }\n}' },
  ],
  Voice: [
    { method: 'POST', path: '/api/voice/calls', title: 'Make Call', description: 'Initiate an outbound voice call', auth: 'API Key', requestBody: '{\n  "from": "+15551234567",\n  "to": "+15559876543",\n  "url": "https://example.com/twiml.xml"\n}', responseExample: '{\n  "success": true,\n  "data": { "callSid": "CAabc123", "status": "queued" }\n}' },
    { method: 'GET', path: '/api/voice/calls', title: 'List Calls', description: 'Retrieve call logs with filters', auth: 'API Key', responseExample: '{\n  "success": true,\n  "data": [...],\n  "meta": { "page": 1, "total": 50 }\n}' },
  ],
  Numbers: [
    { method: 'GET', path: '/api/numbers', title: 'List Numbers', description: 'Get all purchased phone numbers', auth: 'API Key', responseExample: '{\n  "success": true,\n  "data": [...]\n}' },
    { method: 'GET', path: '/api/numbers/available', title: 'Search Numbers', description: 'Search for available phone numbers', auth: 'API Key', responseExample: '{\n  "success": true,\n  "data": [...]\n}' },
    { method: 'POST', path: '/api/numbers/buy', title: 'Buy Number', description: 'Purchase a phone number', auth: 'API Key', requestBody: '{\n  "number": "+15551234567"\n}', responseExample: '{\n  "success": true,\n  "data": { "id": "num_123", "status": "active" }\n}' },
  ],
};

const httpColors: Record<string, string> = {
  GET: 'bg-emerald-500',
  POST: 'bg-blue-500',
  PUT: 'bg-amber-500',
  DELETE: 'bg-red-500',
  PATCH: 'bg-purple-500',
};

export default function ApiReferencePage() {
  const [activeService, setActiveService] = useState('SMS');
  const [copiedEndpoint, setCopiedEndpoint] = useState<string | null>(null);
  const { success } = useToast();

  const copyCode = (code: string, id: string) => {
    navigator.clipboard.writeText(code);
    setCopiedEndpoint(id);
    success('Copied to clipboard');
    setTimeout(() => setCopiedEndpoint(null), 2000);
  };

  return (
    <div className="min-h-screen bg-muted/30">
      <div className="border-b bg-background">
        <div className="container py-8">
          <h1 className="text-3xl font-bold">API Reference</h1>
          <p className="text-muted-foreground mt-1">Complete API documentation for IMS Cloud CPaaS</p>
        </div>
      </div>

      <div className="container py-8">
        <div className="grid gap-8 lg:grid-cols-4">
          {/* Sidebar */}
          <div className="lg:col-span-1">
            <div className="sticky top-20 space-y-1">
              {Object.keys(endpoints).map((service) => (
                <button
                  key={service}
                  onClick={() => setActiveService(service)}
                  className={`w-full text-left rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                    activeService === service ? 'bg-primary text-primary-foreground' : 'hover:bg-accent'
                  }`}
                >
                  {service === 'SMS' && <MessageSquare className="inline mr-2 h-4 w-4" />}
                  {service === 'Voice' && <Phone className="inline mr-2 h-4 w-4" />}
                  {service === 'Numbers' && <Globe className="inline mr-2 h-4 w-4" />}
                  {service}
                </button>
              ))}
            </div>
          </div>

          {/* Content */}
          <div className="lg:col-span-3 space-y-8">
            {endpoints[activeService]?.map((ep, idx) => (
              <Card key={idx} id={ep.path}>
                <CardHeader>
                  <div className="flex items-center gap-3">
                    <Badge className={`${httpColors[ep.method]} text-white`}>{ep.method}</Badge>
                    <code className="text-sm font-mono bg-muted px-2 py-1 rounded">{ep.path}</code>
                    <Badge variant="secondary">{ep.auth}</Badge>
                  </div>
                  <CardTitle className="text-xl mt-3">{ep.title}</CardTitle>
                  <CardDescription>{ep.description}</CardDescription>
                </CardHeader>
                <CardContent className="space-y-4">
                  {ep.requestBody && (
                    <div>
                      <h4 className="text-sm font-medium mb-2">Request Body</h4>
                      <div className="relative">
                        <pre className="rounded-lg bg-muted p-4 text-sm overflow-x-auto">
                          <code>{ep.requestBody}</code>
                        </pre>
                        <Button
                          variant="ghost"
                          size="icon"
                          className="absolute top-2 right-2"
                          onClick={() => copyCode(ep.requestBody!, `${ep.path}-req`)}
                        >
                          {copiedEndpoint === `${ep.path}-req` ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
                        </Button>
                      </div>
                    </div>
                  )}
                  <div>
                    <h4 className="text-sm font-medium mb-2">Response</h4>
                    <div className="relative">
                      <pre className="rounded-lg bg-muted p-4 text-sm overflow-x-auto">
                        <code>{ep.responseExample}</code>
                      </pre>
                      <Button
                        variant="ghost"
                        size="icon"
                        className="absolute top-2 right-2"
                        onClick={() => copyCode(ep.responseExample, `${ep.path}-res`)}
                      >
                        {copiedEndpoint === `${ep.path}-res` ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
                      </Button>
                    </div>
                  </div>
                </CardContent>
              </Card>
            ))}

            {/* Code Examples */}
            <Card>
              <CardHeader>
                <CardTitle>Code Examples</CardTitle>
                <CardDescription>Quick start examples in various languages</CardDescription>
              </CardHeader>
              <CardContent>
                <Tabs defaultValue="curl">
                  <TabsList>
                    <TabsTrigger value="curl">cURL</TabsTrigger>
                    <TabsTrigger value="node">Node.js</TabsTrigger>
                    <TabsTrigger value="python">Python</TabsTrigger>
                    <TabsTrigger value="go">Go</TabsTrigger>
                  </TabsList>
                  <TabsContent value="curl" className="mt-4">
                    <pre className="rounded-lg bg-muted p-4 text-sm overflow-x-auto">
                      <code>{`curl -X POST https://api.imscloud.com/api/sms/send \\
  -H "Authorization: Bearer YOUR_API_KEY" \\
  -H "Content-Type: application/json" \\
  -d '{
    "from": "+15551234567",
    "to": ["+15559876543"],
    "body": "Hello from IMS Cloud!"
  }'`}</code>
                    </pre>
                  </TabsContent>
                  <TabsContent value="node" className="mt-4">
                    <pre className="rounded-lg bg-muted p-4 text-sm overflow-x-auto">
                      <code>{`const axios = require('axios');

const response = await axios.post('https://api.imscloud.com/api/sms/send', {
  from: '+15551234567',
  to: ['+15559876543'],
  body: 'Hello from IMS Cloud!',
}, {
  headers: { Authorization: 'Bearer YOUR_API_KEY' }
});`}</code>
                    </pre>
                  </TabsContent>
                  <TabsContent value="python" className="mt-4">
                    <pre className="rounded-lg bg-muted p-4 text-sm overflow-x-auto">
                      <code>{`import requests

response = requests.post(
    'https://api.imscloud.com/api/sms/send',
    json={
        'from': '+15551234567',
        'to': ['+15559876543'],
        'body': 'Hello from IMS Cloud!'
    },
    headers={'Authorization': 'Bearer YOUR_API_KEY'}
)`}</code>
                    </pre>
                  </TabsContent>
                  <TabsContent value="go" className="mt-4">
                    <pre className="rounded-lg bg-muted p-4 text-sm overflow-x-auto">
                      <code>{`package main

import (
    "bytes"
    "encoding/json"
    "net/http"
)

func main() {
    body := map[string]interface{}{
        "from": "+15551234567",
        "to":   []string{"+15559876543"},
        "body": "Hello from IMS Cloud!",
    }
    jsonBody, _ := json.Marshal(body)
    req, _ := http.NewRequest("POST", "https://api.imscloud.com/api/sms/send", bytes.NewBuffer(jsonBody))
    req.Header.Set("Authorization", "Bearer YOUR_API_KEY")
    req.Header.Set("Content-Type", "application/json")
    client := &http.Client{}
    resp, _ := client.Do(req)
}`}</code>
                    </pre>
                  </TabsContent>
                </Tabs>
              </CardContent>
            </Card>
          </div>
        </div>
      </div>
    </div>
  );
}
