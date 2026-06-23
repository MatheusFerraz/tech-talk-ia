import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  let component: LoginComponent;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('should require email and password', () => {
    component.submit();
    expect(component.form.invalid).toBeTrue();
  });

  it('should show generic error on 401', () => {
    component.form.patchValue({ email: 'a@b.com', password: 'Wrong1' });
    component.submit();
    fixture.detectChanges();

    const req = http.expectOne('/api/v1/auth/login');
    req.flush(
      { status: 'error', error: { code: 'AUTH003', message: 'Invalid credentials' } },
      { status: 401, statusText: 'Unauthorized' }
    );
    fixture.detectChanges();

    expect(component.errorMessage()).toBe('Invalid email or password.');
  });

  it('should show lockout message on 423', () => {
    component.form.patchValue({ email: 'a@b.com', password: 'Pass1' });
    component.submit();

    const req = http.expectOne('/api/v1/auth/login');
    req.flush(
      { status: 'error', error: { code: 'AUTH004', message: 'Locked', lockedUntil: new Date().toISOString() } },
      { status: 423, statusText: 'Locked' }
    );
    fixture.detectChanges();

    expect(component.errorMessage()).toContain('locked');
  });

  it('should disable button while pending', () => {
    component.pending.set(true);
    fixture.detectChanges();
    const btn = fixture.nativeElement.querySelector('button[type="submit"]');
    expect(btn.disabled).toBeTrue();
  });
});
