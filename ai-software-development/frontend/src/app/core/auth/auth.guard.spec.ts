import { TestBed } from '@angular/core/testing';
import { Router, ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';
import { routes } from '../../app.routes';

describe('authGuard', () => {
  let router: Router;
  let authService: AuthService;

  function runGuard(url: string) {
    const state = { url } as RouterStateSnapshot;
    const route = {} as ActivatedRouteSnapshot;
    return TestBed.runInInjectionContext(() => authGuard(route, state));
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    router = TestBed.inject(Router);
    authService = TestBed.inject(AuthService);
  });

  it('unauthenticated_redirectsToLoginWithReturnUrl', () => {
    const result = runGuard('/cards');
    expect(result).not.toBe(true);
    // Should be a UrlTree pointing to /login
    const urlTree = router.parseUrl((result as any).toString());
    expect(urlTree.queryParams['returnUrl']).toBe('/cards');
  });

  it('authenticated_allowsAccess', () => {
    (authService as any)._currentUser.set({ id: '1', email: 'a@b.com', displayName: 'alice' });
    const result = runGuard('/cards');
    expect(result).toBeTrue();
  });
});
