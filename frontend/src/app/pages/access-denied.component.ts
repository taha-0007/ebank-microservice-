import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-access-denied',
  imports: [RouterLink],
  template: `
    <section class="shell">
      <div class="panel">
        <p class="eyebrow">Accès restreint</p>
        <h1>Accès refusé</h1>
        <p class="muted">Votre compte ne possède pas le rôle requis pour consulter cet espace.</p>
        <a class="button" routerLink="/">Retour à l’accueil</a>
      </div>
    </section>
  `,
})
export class AccessDeniedComponent {}
