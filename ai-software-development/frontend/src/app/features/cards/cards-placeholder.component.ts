import { Component, inject } from '@angular/core';
import { AuthService } from '../../core/auth/auth.service';

// Placeholder for F03 (Card Browsing) — will be replaced when F03 is implemented
@Component({
  selector: 'app-cards-placeholder',
  standalone: true,
  template: `
    <div style="padding:2rem; font-family:system-ui">
      <h1>AWS Flash Cards</h1>
      <p>Welcome, <strong>{{ auth.currentUser()?.displayName }}</strong>!</p>
      <p style="color:#6b7280">Card listing will be available in F03.</p>
      <button (click)="logout()" style="margin-top:1rem; padding:.5rem 1rem; cursor:pointer">
        Sign out
      </button>
    </div>
  `
})
export class CardsPlaceholderComponent {
  protected readonly auth = inject(AuthService);

  logout(): void {
    this.auth.logout().subscribe();
  }
}
