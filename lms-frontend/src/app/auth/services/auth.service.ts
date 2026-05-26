import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap, throwError, catchError } from 'rxjs';
import { Router } from '@angular/router';

import { environment } from '../../../environments/environment';
import { LoginRequest, RegisterRequest, AuthResponse } from '../models/auth.models';
import { TokenStorageService } from '../../core/services/token-storage.service';

@Injectable({ providedIn: 'root' })
export class AuthService {

  private readonly baseUrl = `${environment.apiUrl}/auth`;

  constructor(
    private http: HttpClient,
    private tokenStorage: TokenStorageService,
    private router: Router
  ) {}

  /**
   * POST /api/auth/login
   * Authenticates user and stores JWT tokens.
   */
  login(credentials: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/login`, credentials).pipe(
      tap((response: AuthResponse) => {
        if (response?.accessToken) {
          this.tokenStorage.saveToken(response.accessToken);

          if (response.refreshToken) {
            this.tokenStorage.saveRefreshToken(response.refreshToken);
          }

          const user = this.tokenStorage.decodeToken(response.accessToken);
          if (user) {
            this.tokenStorage.saveUser(user);
          }
        }
      }),
      catchError((err: unknown) => throwError(() => err))
    );
  }

  /**
   * POST /api/auth/register
   * Registers a new library member.
   */
  register(data: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/register`, data).pipe(
      catchError((err: unknown) => throwError(() => err))
    );
  }

  /**
   * Checks whether the current session is authenticated.
   */
  isAuthenticated(): boolean {
    return this.tokenStorage.isLoggedIn();
  }

  /**
   * Clears session data and navigates to login.
   */
  logout(): void {
    this.tokenStorage.clear();
    this.router.navigate(['/auth/login']);
  }

  /**
   * Returns the currently logged-in user info.
   */
  getCurrentUser() {
    return this.tokenStorage.getUser();
  }
}
