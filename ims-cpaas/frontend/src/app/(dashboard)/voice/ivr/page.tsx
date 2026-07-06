'use client';

import { useState } from 'react';
import { Plus, Save, Play, Pause, Trash2, GripVertical, Phone, MessageSquare, Split, Voicemail, Webhook, RotateCcw } from 'lucide-react';
import { PageHeader } from '@/components/layout/PageHeader';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Separator } from '@/components/ui/separator';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';

interface IVRNode {
  id: string;
  type: string;
  label: string;
  children?: string[];
}

const defaultNodes: IVRNode[] = [
  { id: '1', type: 'greeting', label: 'Welcome Message', children: ['2'] },
  { id: '2', type: 'menu', label: 'Main Menu', children: ['3', '4', '5', '6'] },
  { id: '3', type: 'forward', label: 'Forward to Sales', children: [] },
  { id: '4', type: 'forward', label: 'Forward to Support', children: [] },
  { id: '5', type: 'voicemail', label: 'Leave Voicemail', children: [] },
  { id: '6', type: 'hangup', label: 'Hang Up', children: [] },
];

const nodeConfigs: Record<string, { icon: React.ElementType; color: string; label: string }> = {
  greeting: { icon: Phone, color: 'border-blue-500 bg-blue-50 dark:bg-blue-950', label: 'Greeting' },
  menu: { icon: Split, color: 'border-purple-500 bg-purple-50 dark:bg-purple-950', label: 'Menu' },
  forward: { icon: Phone, color: 'border-green-500 bg-green-50 dark:bg-green-950', label: 'Forward' },
  voicemail: { icon: Voicemail, color: 'border-amber-500 bg-amber-50 dark:bg-amber-950', label: 'Voicemail' },
  hangup: { icon: RotateCcw, color: 'border-red-500 bg-red-50 dark:bg-red-950', label: 'Hang Up' },
  input: { icon: MessageSquare, color: 'border-indigo-500 bg-indigo-50 dark:bg-indigo-950', label: 'Input' },
  webhook: { icon: Webhook, color: 'border-cyan-500 bg-cyan-50 dark:bg-cyan-950', label: 'Webhook' },
};

export default function IVRBuilderPage() {
  const [nodes] = useState<IVRNode[]>(defaultNodes);

  return (
    <div className="space-y-6">
      <PageHeader title="IVR Flow Builder" description="Design your interactive voice response flows">
        <div className="flex items-center gap-2">
          <Badge variant="secondary" className="text-xs">Draft</Badge>
          <Button variant="outline" size="sm"><Play className="mr-2 h-4 w-4" /> Test</Button>
          <Button size="sm"><Save className="mr-2 h-4 w-4" /> Save</Button>
        </div>
      </PageHeader>

      <div className="grid gap-6 lg:grid-cols-4">
        <Card className="lg:col-span-1">
          <CardHeader>
            <CardTitle className="text-sm">Node Types</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2">
            {Object.entries(nodeConfigs).map(([key, config]) => (
              <button
                key={key}
                className="flex items-center gap-3 w-full rounded-lg border p-3 text-left hover:bg-accent transition-colors"
              >
                <div className={`flex h-8 w-8 items-center justify-center rounded-md ${config.color}`}>
                  <config.icon className="h-4 w-4" />
                </div>
                <span className="text-sm font-medium">{config.label}</span>
              </button>
            ))}
          </CardContent>
        </Card>

        <Card className="lg:col-span-3">
          <CardHeader>
            <CardTitle className="text-sm">Flow Canvas</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="min-h-[500px] rounded-lg border-2 border-dashed p-6 space-y-6">
              {/* Start Node */}
              <div className="flex justify-center">
                <div className="rounded-full bg-primary px-4 py-1 text-xs text-primary-foreground">START</div>
              </div>

              {/* Tree */}
              <div className="space-y-4">
                {nodes.map((node, idx) => {
                  const config = nodeConfigs[node.type];
                  const Icon = config?.icon || Phone;
                  return (
                    <div key={node.id}>
                      <div className={`relative rounded-lg border-2 p-4 ${config?.color || ''}`}>
                        <div className="flex items-center justify-between">
                          <div className="flex items-center gap-3">
                            <GripVertical className="h-4 w-4 text-muted-foreground cursor-grab" />
                            <div className={`flex h-10 w-10 items-center justify-center rounded-lg ${config?.color || ''}`}>
                              <Icon className="h-5 w-5" />
                            </div>
                            <div>
                              <p className="font-medium">{node.label}</p>
                              <p className="text-xs text-muted-foreground">Type: {node.type}</p>
                            </div>
                          </div>
                          <div className="flex items-center gap-1">
                            <Button variant="ghost" size="icon"><Plus className="h-4 w-4" /></Button>
                            <Button variant="ghost" size="icon"><Trash2 className="h-4 w-4 text-destructive" /></Button>
                          </div>
                        </div>
                      </div>
                      {node.children && node.children.length > 0 && (
                        <div className="ml-12 mt-2 space-y-2 border-l-2 pl-4">
                          {node.children.map((childId) => {
                            const child = nodes.find((n) => n.id === childId);
                            if (!child) return null;
                            const childConfig = nodeConfigs[child.type];
                            const ChildIcon = childConfig?.icon || Phone;
                            return (
                              <div key={child.id} className={`rounded-lg border p-3 ${childConfig?.color || ''}`}>
                                <div className="flex items-center gap-2">
                                  <ChildIcon className="h-4 w-4" />
                                  <span className="text-sm">{child.label}</span>
                                </div>
                              </div>
                            );
                          })}
                        </div>
                      )}
                      {idx < nodes.length - 1 && (
                        <div className="flex justify-center py-1">
                          <div className="h-4 w-0.5 bg-muted-foreground/30" />
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>

              <div className="flex justify-center">
                <div className="rounded-full bg-muted px-4 py-1 text-xs text-muted-foreground">END</div>
              </div>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
