import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, ActivatedRoute } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { ResetPasswordComponent } from './reset-password.component';
import { convertToParamMap } from '@angular/router';
import { of } from 'rxjs';

describe('ResetPasswordComponent', () => {
  let fixture: ComponentFixture<ResetPasswordComponent>;
  let component: ResetPasswordComponent;
  let http: HttpTestingController;

  function makeFixture(token: string | null) {
    TestBed.configureTestingModule({
      imports: [ResetPasswordComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: convertToParamMap(token ? { token } : {})
            }
          }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ResetPasswordComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  }

  afterEach(() => {
    http.verify();
    TestBed.resetTestingModule();
  });

  it('should read token from query params', () => {
    makeFixture('my-token');
    expect(component.token()).toBe('my-token');
  });

  it('should show success after valid reset', () => {
    makeFixture('valid-token');
    component.form.patchValue({ newPassword: 'NewPass99' });
    component.submit();

    const req = http.expectOne('/api/v1/auth/password/reset');
    req.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(component.success()).toBeTrue();
  });

  it('should show error on 410 (expired token)', () => {
    makeFixture('expired-token');
    component.form.patchValue({ newPassword: 'NewPass99' });
    component.submit();

    const req = http.expectOne('/api/v1/auth/password/reset');
    req.flush(
      { status: 'error', error: { code: 'AUTH006', message: 'Expired' } },
      { status: 410, statusText: 'Gone' }
    );
    fixture.detectChanges();

    expect(component.errorMessage()).toContain('expired');
  });

  it('should validate password requirements', () => {
    makeFixture('token');
    component.form.patchValue({ newPassword: 'abc' });
    component.form.get('newPassword')!.markAsTouched();
    fixture.detectChanges();

    expect(component.form.get('newPassword')!.invalid).toBeTrue();
  });
});
