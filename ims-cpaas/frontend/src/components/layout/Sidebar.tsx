'use client';

import { useState } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { cn } from '@/lib/utils';
import {
  LayoutDashboard,
  MessageSquare,
  Phone,
  PhoneCall,
  Globe,
  Key,
  Settings,
  ChevronLeft,
  ChevronRight,
  BarChart3,
  CreditCard,
  FileText,
  Users,
  Activity,
  Bell,
  Search,
  Database,
  Shield,
  BookOpen,
  Menu,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Separator } from '@/components/ui/separator';
import { ScrollArea } from '@/components/ui/scroll-area';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';

interface NavItem {
  label: string;
  href: string;
  icon: React.ElementType;
  badge?: string;
}

interface NavGroup {
  label: string;
  items: NavItem[];
}

const developerNav: NavGroup[] = [
  {
    label: 'Overview',
    items: [
      { label: 'Dashboard', href: '/dashboard', icon: LayoutDashboard },
      { label: 'Usage', href: '/dashboard/usage', icon: BarChart3 },
      { label: 'Billing', href: '/dashboard/billing', icon: CreditCard },
    ],
  },
  {
    label: 'Messaging',
    items: [
      { label: 'SMS Dashboard', href: '/sms', icon: MessageSquare },
      { label: 'Send SMS', href: '/sms/send', icon: MessageSquare },
      { label: 'Templates', href: '/sms/templates', icon: FileText },
      { label: 'Campaigns', href: '/sms/campaigns', icon: Activity },
      { label: 'Logs', href: '/sms/logs', icon: Database },
    ],
  },
  {
    label: 'Voice',
    items: [
      { label: 'Voice Dashboard', href: '/voice', icon: Phone },
      { label: 'Call Logs', href: '/voice/calls', icon: PhoneCall },
      { label: 'Conferences', href: '/voice/conferences', icon: Users },
      { label: 'IVR Builder', href: '/voice/ivr', icon: Activity },
      { label: 'SIP Trunking', href: '/voice/sip-trunking', icon: Globe },
    ],
  },
  {
    label: 'Numbers',
    items: [
      { label: 'My Numbers', href: '/numbers', icon: PhoneCall },
      { label: 'Buy Numbers', href: '/numbers/buy', icon: Globe },
    ],
  },
  {
    label: 'Developers',
    items: [
      { label: 'API Keys', href: '/api-keys', icon: Key },
      { label: 'API Docs', href: '/docs', icon: BookOpen },
    ],
  },
  {
    label: 'Settings',
    items: [
      { label: 'Account', href: '/settings', icon: Settings },
    ],
  },
];

const adminNav: NavGroup[] = [
  {
    label: 'Administration',
    items: [
      { label: 'Admin Dashboard', href: '/admin', icon: Shield },
      { label: 'Subscribers', href: '/admin/subscribers', icon: Users },
      { label: 'System Health', href: '/admin/system-health', icon: Activity },
      { label: 'CDRs', href: '/admin/cdrs', icon: Database },
      { label: 'Alarms', href: '/admin/alarms', icon: Bell },
      { label: 'Tracing', href: '/admin/tracing', icon: Search },
    ],
  },
];

export function Sidebar({ isAdmin = false }: { isAdmin?: boolean }) {
  const pathname = usePathname();
  const [collapsed, setCollapsed] = useState(false);
  const navGroups = isAdmin ? adminNav : developerNav;

  return (
    <aside
      className={cn(
        'fixed left-0 top-0 z-40 flex h-screen flex-col border-r bg-sidebar text-sidebar-foreground transition-all duration-300',
        collapsed ? 'w-16' : 'w-64',
      )}
    >
      <div className={cn('flex h-14 items-center border-b border-sidebar-accent px-4', collapsed && 'justify-center')}>
        {!collapsed && (
          <Link href="/" className="flex items-center gap-2 font-bold text-lg">
            <Phone className="h-5 w-5 text-primary" />
            <span>IMS Cloud</span>
          </Link>
        )}
        {collapsed && (
          <Link href="/" className="flex items-center justify-center">
            <Phone className="h-5 w-5 text-primary" />
          </Link>
        )}
      </div>

      <ScrollArea className="flex-1 px-3 py-2">
        <TooltipProvider delayDuration={0}>
          {navGroups.map((group) => (
            <div key={group.label} className="mb-4">
              {!collapsed && (
                <p className="mb-2 px-2 text-xs font-semibold uppercase tracking-wider text-sidebar-muted">
                  {group.label}
                </p>
              )}
              <nav className="space-y-1">
                {group.items.map((item) => {
                  const isActive = pathname === item.href || pathname.startsWith(item.href + '/');
                  return collapsed ? (
                    <Tooltip key={item.href}>
                      <TooltipTrigger asChild>
                        <Link
                          href={item.href}
                          className={cn(
                            'flex h-10 w-10 items-center justify-center rounded-lg transition-colors',
                            isActive
                              ? 'bg-sidebar-accent text-sidebar-accent-foreground'
                              : 'text-sidebar-muted hover:bg-sidebar-accent hover:text-sidebar-foreground',
                          )}
                        >
                          <item.icon className="h-5 w-5" />
                        </Link>
                      </TooltipTrigger>
                      <TooltipContent side="right">{item.label}</TooltipContent>
                    </Tooltip>
                  ) : (
                    <Link
                      key={item.href}
                      href={item.href}
                      className={cn(
                        'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                        isActive
                          ? 'bg-sidebar-accent text-sidebar-accent-foreground'
                          : 'text-sidebar-muted hover:bg-sidebar-accent hover:text-sidebar-foreground',
                      )}
                    >
                      <item.icon className="h-5 w-5 flex-shrink-0" />
                      <span className="flex-1 truncate">{item.label}</span>
                      {item.badge && (
                        <span className="rounded-full bg-primary px-2 py-0.5 text-xs text-primary-foreground">
                          {item.badge}
                        </span>
                      )}
                    </Link>
                  );
                })}
              </nav>
            </div>
          ))}
        </TooltipProvider>
      </ScrollArea>

      <div className="border-t border-sidebar-accent p-3">
        <Button
          variant="ghost"
          size="sm"
          onClick={() => setCollapsed(!collapsed)}
          className={cn('w-full text-sidebar-muted hover:text-sidebar-foreground', collapsed && 'justify-center')}
        >
          {collapsed ? <ChevronRight className="h-4 w-4" /> : <><ChevronLeft className="h-4 w-4 mr-2" /> Collapse</>}
        </Button>
      </div>
    </aside>
  );
}
