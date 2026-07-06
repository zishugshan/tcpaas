export const APP_NAME = 'IMS Cloud CPaaS';
export const APP_VERSION = '1.0.0';

export const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || '/api';
export const WS_URL = process.env.NEXT_PUBLIC_WS_URL || '';

export const ROUTES = {
  HOME: '/',
  LOGIN: '/login',
  REGISTER: '/register',
  FORGOT_PASSWORD: '/forgot-password',
  RESET_PASSWORD: '/reset-password',
  DASHBOARD: '/dashboard',
  USAGE: '/dashboard/usage',
  BILLING: '/dashboard/billing',
  SMS: '/sms',
  SMS_SEND: '/sms/send',
  SMS_TEMPLATES: '/sms/templates',
  SMS_CAMPAIGNS: '/sms/campaigns',
  SMS_LOGS: '/sms/logs',
  VOICE: '/voice',
  VOICE_CALLS: '/voice/calls',
  VOICE_CONFERENCES: '/voice/conferences',
  VOICE_IVR: '/voice/ivr',
  VOICE_SIP_TRUNKING: '/voice/sip-trunking',
  NUMBERS: '/numbers',
  NUMBERS_BUY: '/numbers/buy',
  API_KEYS: '/api-keys',
  SETTINGS: '/settings',
  ADMIN: '/admin',
  ADMIN_SUBSCRIBERS: '/admin/subscribers',
  ADMIN_SYSTEM_HEALTH: '/admin/system-health',
  ADMIN_CDRS: '/admin/cdrs',
  ADMIN_ALARMS: '/admin/alarms',
  ADMIN_TRACING: '/admin/tracing',
  DOCS: '/docs',
  DOCS_API_REFERENCE: '/docs/api-reference',
} as const;

export const API_ENDPOINTS = {
  AUTH: {
    LOGIN: '/v1/auth/login',
    REGISTER: '/v1/auth/register',
    LOGOUT: '/v1/auth/logout',
    REFRESH: '/v1/auth/refresh',
    FORGOT_PASSWORD: '/v1/auth/forgot-password',
    RESET_PASSWORD: '/v1/auth/reset-password',
    PROFILE: '/v1/auth/me',
  },
  DASHBOARD: {
    STATS: '/v1/dashboard/stats',
    ACTIVITY: '/v1/dashboard/activity',
    USAGE: '/v1/dashboard/usage',
  },
  SMS: {
    SEND: '/v1/sms/send',
    CAMPAIGNS: '/v1/sms/campaigns',
    TEMPLATES: '/v1/sms/templates',
    LOGS: '/v1/sms/messages',
    STATS: '/v1/sms/stats',
  },
  VOICE: {
    CALLS: '/v1/voice/calls',
    CONFERENCES: '/v1/voice/conferences',
    IVR_FLOWS: '/v1/voice/ivr-flows',
    SIP_TRUNKS: '/v1/voice/sip-trunks',
    STATS: '/v1/voice/stats',
  },
  NUMBERS: {
    LIST: '/v1/numbers',
    BUY: '/v1/numbers/purchase',
    RELEASE: '/v1/numbers',
    AVAILABLE: '/v1/numbers/search',
    STATS: '/v1/numbers/stats',
  },
  API_KEYS: {
    LIST: '/v1/api-keys',
    CREATE: '/v1/api-keys',
    REVOKE: '/v1/api-keys/revoke',
  },
  BILLING: {
    SUMMARY: '/v1/billing/summary',
    INVOICES: '/v1/billing/invoices',
    PAYMENT_METHODS: '/v1/billing/payment-methods',
  },
  ADMIN: {
    DASHBOARD: '/v1/admin/dashboard',
    SUBSCRIBERS: '/v1/admin/subscribers',
    SYSTEM_HEALTH: '/v1/admin/system-health',
    CDRS: '/v1/admin/cdrs',
    ALARMS: '/v1/admin/alarms',
    TRACING: '/v1/admin/tracing',
    NODES: '/v1/admin/nodes',
  },
  SETTINGS: {
    PROFILE: '/v1/settings/profile',
    ORGANIZATION: '/v1/settings/organization',
    PROJECTS: '/v1/settings/projects',
  },
} as const;

export const FEATURE_FLAGS = {
  SMS: true,
  VOICE: true,
  NUMBERS: true,
  BILLING: true,
  ADMIN: true,
  SSO: true,
  WEBHOOKS: true,
  TRACING: true,
} as const;

export const PLAN_LIMITS = {
  FREE: { sms: 100, voice: 60, numbers: 1, apiKeys: 2 },
  STARTER: { sms: 5000, voice: 1000, numbers: 5, apiKeys: 10 },
  BUSINESS: { sms: 50000, voice: 10000, numbers: 25, apiKeys: 50 },
  ENTERPRISE: { sms: -1, voice: -1, numbers: -1, apiKeys: -1 },
} as const;

export const PAGINATION = {
  DEFAULT_PAGE_SIZE: 20,
  PAGE_SIZES: [10, 20, 50, 100],
} as const;
