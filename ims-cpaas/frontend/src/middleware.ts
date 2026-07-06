import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';

const publicPaths = ['/login', '/register', '/forgot-password', '/reset-password'];

export function middleware(req: NextRequest) {
  const { pathname } = req.nextUrl;
  const token = req.cookies.get('ims-cpaas-auth')?.value;

  if (pathname.startsWith('/admin') && token !== 'true') {
    return NextResponse.redirect(new URL('/dashboard', req.url));
  }

  if (!token && !publicPaths.includes(pathname)) {
    const loginUrl = new URL('/login', req.url);
    loginUrl.searchParams.set('callbackUrl', pathname);
    return NextResponse.redirect(loginUrl);
  }

  return NextResponse.next();
}

export const config = {
  matcher: [
    '/dashboard/:path*',
    '/sms/:path*',
    '/voice/:path*',
    '/numbers/:path*',
    '/api-keys/:path*',
    '/settings/:path*',
    '/admin/:path*',
  ],
};
