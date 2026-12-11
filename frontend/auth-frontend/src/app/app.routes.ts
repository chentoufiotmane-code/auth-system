import { Routes } from '@angular/router';
import {HomeComponent} from './features/home/home.component';
import {DashboardComponent} from './features/dashboard/dashboard.component';
import {ProfileComponent} from './features/profile/profile.component';
import {CandidatureComponent} from './features/candidature/candidature.component';
import {authGuard} from './core/auth/auth.guard';
import {roleGuard} from './core/auth/role.guard';
import {AdminComponent} from './features/admin/admin.component';
import {ProfessorsComponent} from './features/super-admin/professors/professors.component';
import {ProfessorComponent} from './features/professor/professor.component';

export const routes: Routes = [
  {
    path: '',
    component: HomeComponent,
  },
  {
    path: 'dashboard',
    component: DashboardComponent,
    canActivate: [authGuard],
  },
  {
    path: 'profile',
    component: ProfileComponent,
    canActivate: [authGuard]
  },
  {
    path: 'candidature',
    component: CandidatureComponent,
    canActivate: [authGuard]
  },
  {
    path: 'admin',
    component: AdminComponent,
    canActivate: [roleGuard],
    data: { roles: ['ADMIN'] }
  },
  {
    path: 'super-admin/professeurs',
    component: ProfessorsComponent,
    canActivate: [roleGuard],
    data: { roles: ['ADMIN'] }
  },
  {
    path: 'professeur',
    component: ProfessorComponent,
    canActivate: [roleGuard],
    data: { roles: ['PROFESSEUR'] }
  },
  {
    path: '**',
    redirectTo: '',
  },

];
