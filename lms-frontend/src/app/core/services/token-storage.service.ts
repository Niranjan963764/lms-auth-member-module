import { Injectable } from '@angular/core';
import { UserInfo } from '../../auth/models/auth.models';

const ACCESS_TOKEN_KEY  = 'lms_access_token';
const REFRESH_TOKEN_KEY = 'lms_refresh_token';
const USER_KEY          = 'lms_user';

@Injectable({ providedIn: 'root' })
export class TokenStorageService {

  /** Persist the access token */
  saveToken(token: string): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, token);
  }

  /** Retrieve the access token */
  getToken(): string | null {
    return localStorage.getItem(ACCESS_TOKEN_KEY);
  }

  /** Persist the refresh token */
  saveRefreshToken(token: string): void {
    localStorage.setItem(REFRESH_TOKEN_KEY, token);
  }

  /** Retrieve the refresh token */
  getRefreshToken(): string | null {
    return localStorage.getItem(REFRESH_TOKEN_KEY);
  }

  /** Save decoded user info object */
  saveUser(user: UserInfo): void {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  /** Retrieve saved user info */
  getUser(): UserInfo | null {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as UserInfo;
    } catch {
      return null;
    }
  }

  /** Check if a valid (non-expired) token is present */
  isLoggedIn(): boolean {
    const token = this.getToken();
    if (!token) return false;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      const now = Math.floor(Date.now() / 1000);
      return payload.exp > now;
    } catch {
      return false;
    }
  }

  /** Decode JWT payload and extract user info */
  decodeToken(token: string): UserInfo | null {
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return {
        username: payload.sub || payload.username || '',
        role: payload.role || payload.authorities?.[0] || 'MEMBER',
        exp: payload.exp
      };
    } catch {
      return null;
    }
  }

  /** Clear all auth data from storage */
  clear(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }
}
