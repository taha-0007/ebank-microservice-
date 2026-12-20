import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import Keycloak from 'keycloak-js';

@Component({
  selector: 'app-home-page',
  imports: [RouterLink],
  template: `
    <section class="shell">
      <p class="eyebrow">Banque en ligne</p>
      <h1>Bienvenue chez E-Bank</h1>
      <p class="muted">Accédez à votre espace sécurisé.</p>
      @if (isClient) {
        <a class="button" routerLink="/client">Ouvrir mon espace client</a>
      }
      @if (isAdvisor) {
        <a class="button" routerLink="/advisor">Ouvrir l’espace conseiller</a>
      }
    </section>
  `,
})
export class HomePageComponent {
  private readonly keycloak = inject(Keycloak);

  get isClient(): boolean {
    return (this.keycloak.tokenParsed?.realm_access?.roles ?? []).includes('CLIENT');
  }

  get isAdvisor(): boolean {
    return (this.keycloak.tokenParsed?.realm_access?.roles ?? []).includes('ADVISOR');
  }
}
