import { Routes } from '@angular/router';
import { AccessDeniedComponent } from './pages/access-denied.component';
import { AdvisorPageComponent } from './pages/advisor-page.component';
import { ClientPageComponent } from './pages/client-page.component';
import { HomePageComponent } from './pages/home-page.component';
import { authGuard } from './security/auth.guard';
import { roleGuard } from './security/role.guard';

export const routes: Routes = [
  { path: '', component: HomePageComponent, canActivate: [authGuard] },
  {
    path: 'client',
    component: ClientPageComponent,
    canActivate: [authGuard, roleGuard],
    data: { role: 'CLIENT' },
  },
  {
    path: 'advisor',
    component: AdvisorPageComponent,
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADVISOR' },
  },
  { path: 'access-denied', component: AccessDeniedComponent },
  { path: '**', redirectTo: '' },
];
