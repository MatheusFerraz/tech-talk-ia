import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="auth-page">
      <div class="auth-card">
        <h1>Reset password</h1>

        @if (submitted()) {
          <div class="alert alert-success" role="status">
            If an account exists for that email, a reset link has been sent.
            Check your inbox.
          </div>
          <div class="auth-footer">
            <a routerLink="/login">Back to sign in</a>
          </div>
        } @else {
          <p style="margin:0 0 1.25rem; color:#6b7280; font-size:.9rem">
            Enter your email and we'll send you a reset link.
          </p>

          <form [formGroup]="form" (ngSubmit)="submit()">
            <div class="form-group">
              <label for="email">Email</label>
              <input
                id="email"
                type="email"
                formControlName="email"
                autocomplete="email"
                [class.invalid]="isInvalid('email')"
              />
              @if (isInvalid('email')) {
                <div class="field-error">Valid email is required.</div>
              }
            </div>

            <button type="submit" class="btn btn-primary" [disabled]="pending()">
              {{ pending() ? 'Sending…' : 'Send reset link' }}
            </button>
          </form>

          <div class="auth-footer">
            <a routerLink="/login">Back to sign in</a>
          </div>
        }
      </div>
    </div>
  `
})
export class ForgotPasswordComponent {
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email]]
  });

  readonly pending = signal(false);
  readonly submitted = signal(false);

  isInvalid(field: string): boolean {
    const ctrl = this.form.get(field);
    return !!(ctrl?.invalid && ctrl.touched);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.pending.set(true);
    const { email } = this.form.getRawValue();

    this.auth.forgotPassword(email!).subscribe({
      next: () => {
        this.pending.set(false);
        this.submitted.set(true);
      },
      error: () => {
        // Always show the success state to avoid leaking account existence
        this.pending.set(false);
        this.submitted.set(true);
      }
    });
  }
}
