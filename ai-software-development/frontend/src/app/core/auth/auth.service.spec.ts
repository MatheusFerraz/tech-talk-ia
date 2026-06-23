import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), AuthService]
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('register_callsApiAndUpdatesSignals', () => {
    const payload = { email: 'a@b.com', password: 'Pass1234', displayName: 'alice' };
    const userResp = { id: '1', email: 'a@b.com', displayName: 'alice' };

    service.register(payload).subscribe(user => {
      expect(user.email).toBe('a@b.com');
    });

    const req = http.expectOne('/api/v1/auth/register');
    expect(req.request.method).toBe('POST');
    req.flush({ status: 'success', data: userResp });

    expect(service.isAuthenticated()).toBeTrue();
    expect(service.currentUser()?.displayName).toBe('alice');
  });

  it('login_genericErrorOn401', () => {
    let errorCaught = false;

    service.login({ email: 'a@b.com', password: 'Wrong1' }).subscribe({
      error: () => { errorCaught = true; }
    });

    const req = http.expectOne('/api/v1/auth/login');
    req.flush({ status: 'error', error: { code: 'AUTH003', message: 'Invalid credentials' } },
      { status: 401, statusText: 'Unauthorized' });

    expect(errorCaught).toBeTrue();
    expect(service.isAuthenticated()).toBeFalse();
  });

  it('logout_clearsSignalsAndCallsApi', () => {
    // Seed a user in state
    (service as any)._currentUser.set({ id: '1', email: 'a@b.com', displayName: 'alice' });
    expect(service.isAuthenticated()).toBeTrue();

    service.logout().subscribe();

    const req = http.expectOne('/api/v1/auth/logout');
    expect(req.request.method).toBe('POST');
    req.flush(null, { status: 204, statusText: 'No Content' });

    expect(service.isAuthenticated()).toBeFalse();
    expect(service.currentUser()).toBeNull();
  });

  it('loadCurrentUser_on401_returnsNull', () => {
    let result: any = 'not-set';

    service.loadCurrentUser().subscribe(u => { result = u; });

    const req = http.expectOne('/api/v1/auth/me');
    req.flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(result).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
  });
});
