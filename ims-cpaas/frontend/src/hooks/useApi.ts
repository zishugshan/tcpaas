'use client';

import {
  useQuery,
  useMutation,
  useQueryClient,
  type UseQueryOptions,
  type UseMutationOptions,
} from '@tanstack/react-query';
import { apiGet, apiPost, apiPut, apiDelete } from '@/lib/api-client';
import type { ApiResponse, PaginationMeta } from '@/types';
import toast from 'react-hot-toast';

interface PaginationParams {
  page?: number;
  pageSize?: number;
  [key: string]: unknown;
}

export function useApiGet<T>(
  key: string[],
  url: string,
  params?: PaginationParams,
  options?: UseQueryOptions<T, Error, T, string[]>,
) {
  return useQuery<T, Error>({
    queryKey: params ? [...key, params] : key,
    queryFn: async () => {
      const response = await apiGet<ApiResponse<T>>(url, params as Record<string, unknown>);
      if (!response.success) {
        throw new Error(response.error?.message || 'Request failed');
      }
      return response.data as T;
    },
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    ...(options as any),
  });
}

export function useApiGetPaginated<T>(
  key: string[],
  url: string,
  params?: PaginationParams,
) {
  return useQuery<{ items: T[]; meta: PaginationMeta }>({
    queryKey: params ? [...key, params] : key,
    queryFn: async () => {
      const response = await apiGet<ApiResponse<T[]>>(url, params as Record<string, unknown>);
      if (!response.success) {
        throw new Error(response.error?.message || 'Request failed');
      }
      return {
        items: (response.data || []) as T[],
        meta: response.meta || { page: 1, pageSize: 20, total: 0, totalPages: 0 },
      };
    },
  });
}

export function useApiPost<TData, TResponse>(
  url: string,
  options?: UseMutationOptions<TResponse, Error, TData>,
) {
  const queryClient = useQueryClient();
  return useMutation<TResponse, Error, TData>({
    mutationFn: async (data) => {
      const response = await apiPost<ApiResponse<TResponse>>(url, data);
      if (!response.success) {
        throw new Error(response.error?.message || 'Request failed');
      }
      return response.data as TResponse;
    },
    onError: (error) => {
      toast.error(error.message);
    },
    ...options,
  });
}

export function useApiPut<TData, TResponse>(
  url: string,
  options?: UseMutationOptions<TResponse, Error, TData>,
) {
  const queryClient = useQueryClient();
  return useMutation<TResponse, Error, TData>({
    mutationFn: async (data) => {
      const response = await apiPut<ApiResponse<TResponse>>(url, data);
      if (!response.success) {
        throw new Error(response.error?.message || 'Request failed');
      }
      return response.data as TResponse;
    },
    onError: (error) => {
      toast.error(error.message);
    },
    ...options,
  });
}

export function useApiDelete<TResponse>(
  url: string,
  options?: UseMutationOptions<TResponse, Error, void>,
) {
  const queryClient = useQueryClient();
  return useMutation<TResponse, Error, void>({
    mutationFn: async () => {
      const response = await apiDelete<ApiResponse<TResponse>>(url);
      if (!response.success) {
        throw new Error(response.error?.message || 'Request failed');
      }
      return response.data as TResponse;
    },
    onError: (error) => {
      toast.error(error.message);
    },
    ...options,
  });
}
