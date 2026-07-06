'use client';

import toast from 'react-hot-toast';

export function useToast() {
  return {
    success: (message: string) => toast.success(message, { duration: 3000 }),
    error: (message: string) => toast.error(message, { duration: 5000 }),
    info: (message: string) => toast(message, { duration: 3000 }),
    warning: (message: string) => toast(message, {
      duration: 4000,
      icon: '⚠️',
      style: { background: '#fef3c7', color: '#92400e' },
    }),
    dismiss: (id?: string) => toast.dismiss(id),
    loading: (message: string) => toast.loading(message),
  };
}
