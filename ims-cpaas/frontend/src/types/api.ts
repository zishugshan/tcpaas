export interface ApiResponse<T = unknown> {
  success: boolean;
  data?: T;
  error?: ApiError;
  meta?: PaginationMeta;
}

export interface ApiError {
  code: string;
  message: string;
  details?: Record<string, string[]>;
  status: number;
}

export interface PaginationMeta {
  page: number;
  pageSize: number;
  total: number;
  totalPages: number;
}

export interface User {
  id: string;
  email: string;
  name: string;
  avatar?: string;
  role: UserRole;
  organizationId: string;
  isActive: boolean;
  mfaEnabled: boolean;
  createdAt: string;
  updatedAt: string;
}

export type UserRole = 'admin' | 'developer' | 'viewer' | 'billing';

export interface Organization {
  id: string;
  name: string;
  slug: string;
  plan: PlanTier;
  status: 'active' | 'suspended' | 'trial';
  credits: number;
  monthlySpend: number;
  spendLimit: number;
  createdAt: string;
}

export type PlanTier = 'free' | 'starter' | 'business' | 'enterprise';

export interface Project {
  id: string;
  name: string;
  description?: string;
  organizationId: string;
  defaultSender?: string;
  voiceWebhook?: string;
  smsWebhook?: string;
  statusWebhook?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ApiKey {
  id: string;
  name: string;
  key: string;
  maskedKey: string;
  projectId: string;
  permissions: ApiKeyPermission[];
  lastUsed?: string;
  expiresAt?: string;
  createdAt: string;
  status: 'active' | 'expired' | 'revoked';
}

export type ApiKeyPermission = 'sms:send' | 'sms:read' | 'voice:call' | 'voice:read' | 'numbers:read' | 'numbers:write' | 'billing:read' | 'admin:read';

export interface SMSCampaign {
  id: string;
  name: string;
  status: 'draft' | 'scheduled' | 'sending' | 'completed' | 'paused' | 'failed';
  type: 'promotional' | 'transactional' | 'otp';
  templateId?: string;
  recipientCount: number;
  sentCount: number;
  failedCount: number;
  scheduledAt?: string;
  completedAt?: string;
  createdAt: string;
}

export interface SMSTemplate {
  id: string;
  name: string;
  body: string;
  variables: string[];
  category: string;
  status: 'pending' | 'approved' | 'rejected';
  createdAt: string;
  updatedAt: string;
}

export interface SMSMessage {
  id: string;
  from: string;
  to: string[];
  body: string;
  status: 'queued' | 'sent' | 'delivered' | 'failed' | 'rejected';
  segments: number;
  cost: number;
  campaignId?: string;
  createdAt: string;
  deliveredAt?: string;
  errorCode?: string;
}

export interface CallLog {
  id: string;
  callSid: string;
  from: string;
  to: string;
  direction: 'inbound' | 'outbound';
  status: 'queued' | 'ringing' | 'in-progress' | 'completed' | 'failed' | 'busy' | 'no-answer';
  duration: number;
  cost: number;
  recordingUrl?: string;
  transcription?: string;
  startedAt: string;
  endedAt?: string;
}

export interface Conference {
  id: string;
  name: string;
  friendlyName: string;
  status: 'initiating' | 'in-progress' | 'completed' | 'failed';
  participantCount: number;
  maxParticipants: number;
  record: boolean;
  startedAt: string;
  endedAt?: string;
}

export interface ConferenceParticipant {
  id: string;
  conferenceId: string;
  phone: string;
  role: 'moderator' | 'participant';
  muted: boolean;
  joinedAt: string;
  leftAt?: string;
}

export interface IVRFlow {
  id: string;
  name: string;
  description?: string;
  nodes: IVRNode[];
  edges: IVREdge[];
  status: 'draft' | 'active' | 'archived';
  createdAt: string;
  updatedAt: string;
}

export interface IVRNode {
  id: string;
  type: 'greeting' | 'menu' | 'input' | 'forward' | 'voicemail' | 'hangup' | 'play' | 'record' | 'webhook' | 'condition';
  label: string;
  config: Record<string, unknown>;
  position: { x: number; y: number };
}

export interface IVREdge {
  id: string;
  source: string;
  target: string;
  label?: string;
  condition?: string;
}

export interface SIPTrunk {
  id: string;
  name: string;
  host: string;
  port: number;
  protocol: 'udp' | 'tcp' | 'tls';
  codecs: string[];
  ipWhitelist: string[];
  terminationUri: string;
  originationUri: string;
  status: 'active' | 'inactive' | 'error';
      inbound: boolean;
      outbound: boolean;
  concurrentCalls: number;
  maxConcurrentCalls: number;
  createdAt: string;
}

export interface PhoneNumber {
  id: string;
  number: string;
  formattedNumber: string;
  country: string;
  region: string;
  type: 'local' | 'national' | 'mobile' | 'toll-free';
  capabilities: {
    sms: boolean;
    voice: boolean;
    mms: boolean;
  };
  monthlyCost: number;
  setupCost: number;
  status: 'active' | 'released' | 'ported';
  projectId?: string;
  smsUrl?: string;
  voiceUrl?: string;
  statusCallback?: string;
  createdAt: string;
}

export interface AvailableNumber {
  number: string;
  formattedNumber: string;
  country: string;
  region: string;
  type: PhoneNumber['type'];
  capabilities: PhoneNumber['capabilities'];
  monthlyCost: number;
  setupCost: number;
}

export interface DashboardStats {
  totalSmsSent: number;
  totalVoiceMinutes: number;
  totalNumbers: number;
  monthlySpend: number;
  smsGrowth: number;
  voiceGrowth: number;
  numberGrowth: number;
  spendGrowth: number;
  activeProjects: number;
  apiCalls: number;
  apiCallsGrowth: number;
}

export interface UsageDataPoint {
  date: string;
  sms: number;
  voice: number;
  cost: number;
}

export interface ActivityEntry {
  id: string;
  type: 'sms_sent' | 'voice_call' | 'number_purchased' | 'api_key_created' | 'payment' | 'project_created' | 'alert';
  description: string;
  metadata?: Record<string, string>;
  createdAt: string;
}

export interface Invoice {
  id: string;
  number: string;
  status: 'draft' | 'open' | 'paid' | 'overdue' | 'cancelled';
  amount: number;
  currency: string;
  paidAt?: string;
  dueDate: string;
  createdAt: string;
  lineItems: InvoiceLineItem[];
}

export interface InvoiceLineItem {
  description: string;
  quantity: number;
  unitPrice: number;
  total: number;
}

export interface PaymentMethod {
  id: string;
  type: 'card' | 'bank' | 'crypto';
  last4?: string;
  brand?: string;
  expMonth?: number;
  expYear?: number;
  isDefault: boolean;
  status: 'active' | 'expired' | 'failed';
  createdAt: string;
}

export interface SystemHealth {
  overall: 'healthy' | 'degraded' | 'critical';
  nodes: NodeHealth[];
  uptime: number;
  lastChecked: string;
}

export interface NodeHealth {
  id: string;
  name: string;
  type: 'smsc' | 'mgw' | 'sbc' | 'hss' | 'as' | 'media' | 'api-gateway' | 'database' | 'cache';
  status: 'up' | 'down' | 'degraded';
  cpu: number;
  memory: number;
  load: number;
  responseTime: number;
  lastSeen: string;
  version: string;
}

export interface Alarm {
  id: string;
  severity: 'critical' | 'major' | 'minor' | 'warning';
  category: 'network' | 'system' | 'service' | 'security' | 'billing';
  title: string;
  description: string;
  source: string;
  acknowledged: boolean;
  acknowledgedBy?: string;
  acknowledgedAt?: string;
  resolvedAt?: string;
  createdAt: string;
}

export interface CDR {
  id: string;
    callSid: string;
  sourceNumber: string;
  destinationNumber: string;
  direction: 'inbound' | 'outbound';
  duration: number;
  cost: number;
  rate: number;
  codec: string;
  mediaIp: string;
  mediaPort: number;
  pdd: number;
  mos: number;
  callerId: string;
  callType: 'sms' | 'voice' | 'video';
  startTime: string;
  endTime: string;
  sipCodes: { invite: number; bye: number };
  errorCode?: string;
}

export interface TraceSpan {
  id: string;
  traceId: string;
  parentSpanId?: string;
  name: string;
  service: string;
  operation: string;
  startTime: string;
  duration: number;
  status: 'ok' | 'error';
  tags: Record<string, string>;
  logs: TraceLog[];
}

export interface TraceLog {
  timestamp: string;
  message: string;
  fields: Record<string, string>;
}

export interface SearchResult<T> {
  items: T[];
  meta: PaginationMeta;
}

export interface WebhookConfig {
  id: string;
  url: string;
  events: string[];
  secret: string;
  status: 'active' | 'disabled';
  lastTriggered?: string;
  lastSuccess?: string;
  createdAt: string;
}
