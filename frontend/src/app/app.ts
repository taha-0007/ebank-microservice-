import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import Keycloak from 'keycloak-js';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly keycloak = inject(Keycloak);

  get username(): string {
    return this.keycloak.tokenParsed?.['preferred_username'] ?? 'utilisateur';
  }

  get isClient(): boolean {
    return this.roles.includes('CLIENT');
  }

  get isAdvisor(): boolean {
    return this.roles.includes('ADVISOR');
  }

  logout(): void {
    void this.keycloak.logout({ redirectUri: window.location.origin });
  }

  private get roles(): string[] {
    return this.keycloak.tokenParsed?.realm_access?.roles ?? [];
  }
}
