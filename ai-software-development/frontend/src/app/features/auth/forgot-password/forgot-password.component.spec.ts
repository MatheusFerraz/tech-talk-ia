import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { ForgotPasswordComponent } from './forgot-password.component';

describe('ForgotPasswordComponent', () => {
  let fixture: ComponentFixture<ForgotPasswordComponent>;
  let component: ForgotPasswordComponent;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ForgotPasswordComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ForgotPasswordComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('should show success state after submit regardless of server response', () => {
    component.form.patchValue({ email: 'a@b.com' });
    component.submit();

    const req = http.expectOne('/api/v1/auth/password/forgot');
    req.flush({ status: 'success', data: { message: 'sent' } }, { status: 202, statusText: 'Accepted' });
    fixture.detectChanges();

    expect(component.submitted()).toBeTrue();
  });

  it('should show success state even on server error', () => {
    component.form.patchValue({ email: 'nobody@b.com' });
    component.submit();

    const req = http.expectOne('/api/v1/auth/password/forgot');
    req.flush({}, { status: 500, statusText: 'Error' });
    fixture.detectChanges();

    expect(component.submitted()).toBeTrue();
  });
});
