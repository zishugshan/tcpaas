'use client';

import { useRouter } from 'next/navigation';
import { MessageSquare, Phone, Globe, Key, FileText, Plus } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { ROUTES } from '@/lib/constants';

const actions = [
  { label: 'Send SMS', icon: MessageSquare, href: ROUTES.SMS_SEND, color: 'bg-blue-500 hover:bg-blue-600' },
  { label: 'Make Call', icon: Phone, href: '#', color: 'bg-green-500 hover:bg-green-600' },
  { label: 'Buy Number', icon: Globe, href: ROUTES.NUMBERS_BUY, color: 'bg-purple-500 hover:bg-purple-600' },
  { label: 'Create API Key', icon: Key, href: ROUTES.API_KEYS, color: 'bg-amber-500 hover:bg-amber-600' },
  { label: 'Template', icon: FileText, href: ROUTES.SMS_TEMPLATES, color: 'bg-indigo-500 hover:bg-indigo-600' },
  { label: 'New Campaign', icon: Plus, href: ROUTES.SMS_CAMPAIGNS, color: 'bg-rose-500 hover:bg-rose-600' },
];

export function QuickActions() {
  const router = useRouter();

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg">Quick Actions</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="grid grid-cols-2 gap-2">
          {actions.map((action) => (
            <Button
              key={action.label}
              variant="outline"
              className="flex items-center gap-2 h-auto py-3 justify-start"
              onClick={() => router.push(action.href)}
            >
              <div className={`flex h-8 w-8 items-center justify-center rounded-lg text-white ${action.color}`}>
                <action.icon className="h-4 w-4" />
              </div>
              <span className="text-sm font-medium">{action.label}</span>
            </Button>
          ))}
        </div>
      </CardContent>
    </Card>
  );
}
