import { Component, inject, signal } from '@angular/core';
import { RouterLink, Router } from '@angular/router';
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
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="auth-page">
      <div class="auth-card">
        <h1>Create account</h1>

        @if (serverError()) {
          <div class="alert alert-error" role="alert">{{ serverError() }}</div>
        }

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
              <div class="field-error">Valid email is required (max 254 characters).</div>
            }
          </div>

          <div class="form-group">
            <label for="displayName">Display name</label>
            <input
              id="displayName"
              type="text"
              formControlName="displayName"
              autocomplete="username"
              [class.invalid]="isInvalid('displayName')"
            />
            @if (isInvalid('displayName')) {
              <div class="field-error">
                3–30 characters, letters, digits, and underscores only.
              </div>
            }
          </div>

          <div class="form-group">
            <label for="password">Password</label>
            <input
              id="password"
              type="password"
              formControlName="password"
              autocomplete="new-password"
              [class.invalid]="isInvalid('password')"
            />
            @if (isInvalid('password')) {
              @if (form.get('password')?.errors?.['length']) {
                <div class="field-error">Password must be 8–72 characters.</div>
              }
              @if (form.get('password')?.errors?.['letter']) {
                <div class="field-error">Password must contain at least one letter.</div>
              }
              @if (form.get('password')?.errors?.['number']) {
                <div class="field-error">Password must contain at least one number.</div>
              }
            }
          </div>

          <div class="form-group">
            <label for="confirmPassword">Confirm password</label>
            <input
              id="confirmPassword"
              type="password"
              formControlName="confirmPassword"
              autocomplete="new-password"
              [class.invalid]="isInvalid('confirmPassword') || form.errors?.['mismatch']"
            />
            @if (form.errors?.['mismatch'] && form.get('confirmPassword')?.touched) {
              <div class="field-error">Passwords do not match.</div>
            }
          </div>

          <button type="submit" class="btn btn-primary" [disabled]="pending()">
            {{ pending() ? 'Creating account…' : 'Create account' }}
          </button>
        </form>

        <div class="auth-footer">
          Already have an account? <a routerLink="/login">Sign in</a>
        </div>
      </div>
    </div>
  `
})
export class RegisterComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  readonly form = this.fb.group(
    {
      email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
      displayName: [
        '',
        [
          Validators.required,
          Validators.minLength(3),
          Validators.maxLength(30),
          Validators.pattern(/^[A-Za-z0-9_]+$/)
        ]
      ],
      password: ['', [Validators.required, passwordValidator]],
      confirmPassword: ['', Validators.required]
    },
    { validators: passwordsMatchValidator }
  );

  readonly pending = signal(false);
  readonly serverError = signal<string | null>(null);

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
    this.serverError.set(null);

    const { email, password, displayName } = this.form.getRawValue();

    this.auth.register({ email: email!, password: password!, displayName: displayName! }).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (err: HttpErrorResponse) => {
        this.pending.set(false);
        const code = err.error?.error?.code;
        if (code === 'AUTH001') {
          this.serverError.set('Email already registered. Try signing in instead.');
        } else if (code === 'AUTH002') {
          this.serverError.set('Display name already taken. Please choose another.');
        } else {
          this.serverError.set('Registration failed. Please check your details and try again.');
        }
      }
    });
  }
}

function passwordsMatchValidator(group: AbstractControl): ValidationErrors | null {
  const pw = group.get('password')?.value;
  const confirm = group.get('confirmPassword')?.value;
  return pw && confirm && pw !== confirm ? { mismatch: true } : null;
}
