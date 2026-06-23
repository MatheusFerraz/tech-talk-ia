import { Component, inject, signal, OnInit } from '@angular/core';
import { RouterLink, Router, ActivatedRoute } from '@angular/router';
import {
  ReactiveFormsModule,
  FormBuilder,
  Validators,
  AbstractControl,
  ValidationErrors
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../../core/auth/auth.service';

function passwordValidator(ctrl: AbstractControl): ValidationErrors | null {
  const val: string = ctrl.value ?? '';
  const errors: ValidationErrors = {};
  if (val.length < 8 || val.length > 72) errors['length'] = true;
  if (!/[A-Za-z]/.test(val)) errors['letter'] = true;
  if (!/[0-9]/.test(val)) errors['number'] = true;
  return Object.keys(errors).length ? errors : null;
}

@Component({
  selector: 'app-reset-password',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="auth-page">
      <div class="auth-card">
        <h1>Choose a new password</h1>

        @if (success()) {
          <div class="alert alert-success" role="status">
            Password updated! You can now sign in with your new password.
          </div>
          <div class="auth-footer">
            <a routerLink="/login">Go to sign in</a>
          </div>
        } @else {
          @if (errorMessage()) {
            <div class="alert alert-error" role="alert">{{ errorMessage() }}</div>
          }

          @if (!token()) {
            <div class="alert alert-error" role="alert">
              Invalid or missing reset token. Please request a new reset link.
            </div>
            <div class="auth-footer"><a routerLink="/forgot-password">Request new link</a></div>
          } @else {
            <form [formGroup]="form" (ngSubmit)="submit()">
              <div class="form-group">
                <label for="newPassword">New password</label>
                <input
                  id="newPassword"
                  type="password"
                  formControlName="newPassword"
                  autocomplete="new-password"
                  [class.invalid]="isInvalid('newPassword')"
                />
                @if (isInvalid('newPassword')) {
                  @if (form.get('newPassword')?.errors?.['length']) {
                    <div class="field-error">Password must be 8–72 characters.</div>
                  }
                  @if (form.get('newPassword')?.errors?.['letter']) {
                    <div class="field-error">Password must contain at least one letter.</div>
                  }
                  @if (form.get('newPassword')?.errors?.['number']) {
                    <div class="field-error">Password must contain at least one number.</div>
                  }
                }
              </div>

              <button type="submit" class="btn btn-primary" [disabled]="pending()">
                {{ pending() ? 'Updating…' : 'Update password' }}
              </button>
            </form>
          }
        }
      </div>
    </div>
  `
})
export class ResetPasswordComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);

  readonly form = this.fb.group({
    newPassword: ['', [Validators.required, passwordValidator]]
  });

  readonly token = signal<string | null>(null);
  readonly pending = signal(false);
  readonly success = signal(false);
  readonly errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    const tokenParam = this.route.snapshot.queryParamMap.get('token');
    this.token.set(tokenParam);
  }

  isInvalid(field: string): boolean {
    const ctrl = this.form.get(field);
    return !!(ctrl?.invalid && ctrl.touched);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const token = this.token();
    if (!token) return;

    this.pending.set(true);
    this.errorMessage.set(null);

    const { newPassword } = this.form.getRawValue();

    this.auth.resetPassword(token, newPassword!).subscribe({
      next: () => {
        this.pending.set(false);
        this.success.set(true);
      },
      error: (err: HttpErrorResponse) => {
        this.pending.set(false);
        if (err.status === 410) {
          this.errorMessage.set('Reset link expired or already used. Request a new one.');
        } else {
          this.errorMessage.set('Failed to reset password. Please try again.');
        }
      }
    });
  }
}
