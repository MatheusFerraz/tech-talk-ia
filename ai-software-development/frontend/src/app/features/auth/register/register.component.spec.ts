import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { RegisterComponent } from './register.component';

describe('RegisterComponent', () => {
  let fixture: ComponentFixture<RegisterComponent>;
  let component: RegisterComponent;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(RegisterComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('should require all fields', () => {
    component.form.markAllAsTouched();
    fixture.detectChanges();
    expect(component.form.invalid).toBeTrue();
  });

  it('should validate email format', () => {
    component.form.patchValue({ email: 'not-an-email' });
    component.form.get('email')!.markAsTouched();
    expect(component.form.get('email')!.invalid).toBeTrue();
  });

  it('should enforce displayName pattern', () => {
    component.form.patchValue({ displayName: 'bad name!' });
    expect(component.form.get('displayName')!.invalid).toBeTrue();
  });

  it('should validate password length', () => {
    component.form.patchValue({ password: 'Ab1' });
    expect(component.form.get('password')!.errors?.['length']).toBeTrue();
  });

  it('should validate password has letter', () => {
    component.form.patchValue({ password: '12345678' });
    expect(component.form.get('password')!.errors?.['letter']).toBeTrue();
  });

  it('should validate password has number', () => {
    component.form.patchValue({ password: 'abcdefgh' });
    expect(component.form.get('password')!.errors?.['number']).toBeTrue();
  });

  it('should show error on duplicate email (AUTH001)', () => {
    component.form.patchValue({
      email: 'a@b.com', password: 'Pass1234',
      displayName: 'alice', confirmPassword: 'Pass1234'
    });

    component.submit();
    fixture.detectChanges();

    const req = http.expectOne('/api/v1/auth/register');
    req.flush(
      { status: 'error', error: { code: 'AUTH001', message: 'Email already registered' } },
      { status: 409, statusText: 'Conflict' }
    );
    fixture.detectChanges();

    expect(component.serverError()).toContain('Email already registered');
  });

  it('should disable button while pending', () => {
    component.pending.set(true);
    fixture.detectChanges();
    const btn = fixture.nativeElement.querySelector('button[type="submit"]');
    expect(btn.disabled).toBeTrue();
  });
});
