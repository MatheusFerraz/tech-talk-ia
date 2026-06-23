import { Injectable, signal, computed, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap, catchError, of, map } from 'rxjs';
import { User } from './models/user.model';

interface ApiResponse<T> {
  status: string;
  data: T;
}

export interface RegisterPayload {
  email: string;
  password: string;
  displayName: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  private readonly _currentUser = signal<User | null>(null);

  readonly currentUser = this._currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this._currentUser() !== null);

  register(payload: RegisterPayload): Observable<User> {
    return this.http
      .post<ApiResponse<User>>('/api/v1/auth/register', payload)
      .pipe(
        tap(res => this._currentUser.set(res.data)),
        map(res => res.data)
      );
  }

  login(payload: LoginPayload): Observable<User> {
    return this.http
      .post<ApiResponse<User>>('/api/v1/auth/login', payload)
      .pipe(
        tap(res => this._currentUser.set(res.data)),
        map(res => res.data)
      );
  }

  logout(): Observable<void> {
    return this.http.post<void>('/api/v1/auth/logout', {}).pipe(
      tap(() => this._currentUser.set(null)),
      catchError(() => {
        this._currentUser.set(null);
        return of(undefined as void);
      })
    );
  }

  loadCurrentUser(): Observable<User | null> {
    return this.http.get<ApiResponse<User>>('/api/v1/auth/me').pipe(
      tap(res => this._currentUser.set(res.data)),
      map(res => res.data),
      catchError(() => {
        this._currentUser.set(null);
        return of(null);
      })
    );
  }

  forgotPassword(email: string): Observable<{ message: string }> {
    return this.http
      .post<ApiResponse<{ message: string }>>('/api/v1/auth/password/forgot', { email })
      .pipe(map(res => res.data));
  }

  resetPassword(token: string, newPassword: string): Observable<void> {
    return this.http.post<void>('/api/v1/auth/password/reset', { token, newPassword });
  }
}
