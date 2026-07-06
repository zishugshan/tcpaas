'use client';

import {
  MessageSquare,
  Phone,
  Globe,
  Key,
  CreditCard,
  FolderPlus,
  AlertTriangle,
  type LucideIcon,
} from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Skeleton } from '@/components/ui/skeleton';
import { formatDate } from '@/lib/utils';
import type { ActivityEntry } from '@/types';

const activityIcons: Record<string, LucideIcon> = {
  sms_sent: MessageSquare,
  voice_call: Phone,
  number_purchased: Globe,
  api_key_created: Key,
  payment: CreditCard,
  project_created: FolderPlus,
  alert: AlertTriangle,
};

const activityColors: Record<string, string> = {
  sms_sent: 'bg-blue-100 text-blue-600 dark:bg-blue-900 dark:text-blue-300',
  voice_call: 'bg-green-100 text-green-600 dark:bg-green-900 dark:text-green-300',
  number_purchased: 'bg-purple-100 text-purple-600 dark:bg-purple-900 dark:text-purple-300',
  api_key_created: 'bg-amber-100 text-amber-600 dark:bg-amber-900 dark:text-amber-300',
  payment: 'bg-emerald-100 text-emerald-600 dark:bg-emerald-900 dark:text-emerald-300',
  project_created: 'bg-indigo-100 text-indigo-600 dark:bg-indigo-900 dark:text-indigo-300',
  alert: 'bg-red-100 text-red-600 dark:bg-red-900 dark:text-red-300',
};

interface ActivityFeedProps {
  activities?: ActivityEntry[];
  loading?: boolean;
}

const defaultActivities: ActivityEntry[] = [
  { id: '1', type: 'sms_sent', description: 'Bulk campaign "Summer Sale" sent to 12,450 recipients', createdAt: new Date(Date.now() - 300000).toISOString() },
  { id: '2', type: 'voice_call', description: 'Outbound call to +1-555-0123 (3m 24s)', createdAt: new Date(Date.now() - 1800000).toISOString() },
  { id: '3', type: 'number_purchased', description: 'Purchased +1-555-9876 (Los Angeles, CA)', createdAt: new Date(Date.now() - 3600000).toISOString() },
  { id: '4', type: 'api_key_created', description: 'New API key "production-sms" created', createdAt: new Date(Date.now() - 7200000).toISOString() },
  { id: '5', type: 'payment', description: 'Invoice INV-2024-0042 paid ($1,247.50)', createdAt: new Date(Date.now() - 14400000).toISOString() },
];

export function ActivityFeed({ activities, loading }: ActivityFeedProps) {
  const items = activities || defaultActivities;

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg">Recent Activity</CardTitle>
      </CardHeader>
      <CardContent>
        {loading ? (
          <div className="space-y-4">
            {Array.from({ length: 5 }).map((_, i) => (
              <div key={i} className="flex gap-3">
                <Skeleton className="h-8 w-8 rounded-full" />
                <div className="flex-1 space-y-1">
                  <Skeleton className="h-4 w-3/4" />
                  <Skeleton className="h-3 w-1/4" />
                </div>
              </div>
            ))}
          </div>
        ) : items.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-8 text-center">
            <ActivityIcon type="alert" className="h-12 w-12 text-muted-foreground/30" />
            <p className="mt-2 text-sm text-muted-foreground">No recent activity</p>
          </div>
        ) : (
          <div className="space-y-4">
            {items.map((activity) => {
              const Icon = activityIcons[activity.type] || ActivityIcon;
              return (
                <div key={activity.id} className="flex items-start gap-3">
                  <div className={`flex h-8 w-8 items-center justify-center rounded-full ${activityColors[activity.type] || 'bg-muted'}`}>
                    <Icon type={activity.type} className="h-4 w-4" />
                  </div>
                  <div className="flex-1 min-w-0">
                    <p className="text-sm">{activity.description}</p>
                    <p className="text-xs text-muted-foreground mt-0.5">
                      {formatDate(activity.createdAt, 'relative')}
                    </p>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </CardContent>
    </Card>
  );
}

function ActivityIcon({ type, className }: { type: string; className?: string }) {
  const Icon = activityIcons[type] || MessageSquare;
  return <Icon className={className} />;
}
