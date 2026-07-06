'use client';

import { useCallback, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { useAuthStore } from '@/store/auth-store';
import { apiGet, apiPost } from '@/lib/api-client';
import { API_ENDPOINTS, ROUTES } from '@/lib/constants';
import type { ApiResponse, User, UserRole } from '@/types';

interface LoginInput {
  email: string;
  password: string;
}

interface RegisterInput {
  name: string;
  email: string;
  password: string;
  organizationName?: string;
}

interface RegisterPayload {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  organizationId?: string;
}

interface AuthResult {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  userId: string;
  email: string;
  firstName: string;
  lastName: string;
  roles: string[];
  tenantId: string | null;
  organizationId: string | null;
  emailVerified: boolean;
}

export function useAuth() {
  const router = useRouter();
  const {
    user,
    accessToken,
    isAuthenticated,
    isLoading,
    setUser,
    setTokens,
    setLoading,
    logout: storeLogout,
  } = useAuthStore();

  const login = useCallback(
    async (input: LoginInput) => {
      setLoading(true);
      try {
        const result = await apiPost<AuthResult>(
          API_ENDPOINTS.AUTH.LOGIN,
          input,
        );
        if (result.accessToken) {
          setTokens(result.accessToken, result.refreshToken);
          setUser({
            id: result.userId,
            email: result.email,
            name: (result.firstName + ' ' + result.lastName).trim(),
            role: (result.roles?.includes('ROLE_ADMIN') ? 'admin' : 'developer') as UserRole,
            organizationId: result.organizationId || '',
            isActive: true,
            mfaEnabled: false,
            createdAt: new Date().toISOString(),
            updatedAt: new Date().toISOString(),
          });
          document.cookie = 'ims-cpaas-auth=true; path=/; max-age=86400; SameSite=Lax';
          router.push(ROUTES.DASHBOARD);
          return { success: true };
        }
        return { success: false, error: 'Invalid response from server' };
      } catch (error: unknown) {
        const err = error as { response?: { data?: { error?: { message?: string } } } };
        return {
          success: false,
          error: err.response?.data?.error?.message || 'Login failed',
        };
      } finally {
        setLoading(false);
      }
    },
    [router, setLoading, setTokens, setUser],
  );

  const register = useCallback(
    async (input: RegisterInput) => {
      setLoading(true);
      try {
        const nameParts = input.name.trim().split(/\s+/);
        const payload: RegisterPayload = {
          firstName: nameParts[0] || input.name,
          lastName: nameParts.slice(1).join(' ') || '',
          email: input.email,
          password: input.password,
        };
        if (input.organizationName) {
          payload.organizationId = input.organizationName;
        }
        const result = await apiPost<AuthResult>(
          API_ENDPOINTS.AUTH.REGISTER,
          payload,
        );
        if (result.accessToken) {
          setTokens(result.accessToken, result.refreshToken);
          setUser({
            id: result.userId,
            email: result.email,
            name: (result.firstName + ' ' + result.lastName).trim(),
            role: (result.roles?.includes('ROLE_ADMIN') ? 'admin' : 'developer') as UserRole,
            organizationId: result.organizationId || '',
            isActive: true,
            mfaEnabled: false,
            createdAt: new Date().toISOString(),
            updatedAt: new Date().toISOString(),
          });
          document.cookie = 'ims-cpaas-auth=true; path=/; max-age=86400; SameSite=Lax';
          router.push(ROUTES.DASHBOARD);
          return { success: true };
        }
        return { success: false, error: 'Invalid response from server' };
      } catch (error: unknown) {
        const err = error as { response?: { data?: { error?: { message?: string } } } };
        return {
          success: false,
          error: err.response?.data?.error?.message || 'Registration failed',
        };
      } finally {
        setLoading(false);
      }
    },
    [router, setLoading, setTokens, setUser],
  );

  const logout = useCallback(async () => {
    try {
      await apiPost(API_ENDPOINTS.AUTH.LOGOUT);
    } catch {
      // Logout even if API call fails
    }
    document.cookie = 'ims-cpaas-auth=; path=/; max-age=0; SameSite=Lax';
    storeLogout();
    router.push(ROUTES.LOGIN);
  }, [router, storeLogout]);

  const refreshProfile = useCallback(async () => {
    try {
      const response = await apiGet<Record<string, unknown>>(
        API_ENDPOINTS.AUTH.PROFILE,
      );
      if (response && response.email) {
        setUser({
          id: String(response.id || ''),
          email: String(response.email),
          name: ((response.firstName || '') + ' ' + (response.lastName || '')).trim(),
          role: ((response.roles as string[])?.includes('ROLE_ADMIN') ? 'admin' : 'developer') as UserRole,
          organizationId: String(response.organizationId || ''),
          isActive: Boolean(response.enabled ?? true),
          mfaEnabled: false,
          createdAt: String(response.createdAt || new Date().toISOString()),
          updatedAt: String(response.lastLoginAt || new Date().toISOString()),
        });
      }
    } catch {
      // Silently fail
    }
  }, [setUser]);

  useEffect(() => {
    if (isAuthenticated && accessToken) {
      refreshProfile();
    }
  }, [isAuthenticated, accessToken, refreshProfile]);

  return {
    user,
    isAuthenticated,
    isLoading,
    login,
    register,
    logout,
    refreshProfile,
  };
}
