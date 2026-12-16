import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {Home} from './home/home';
import {CreditForm} from './credits/credit-form';
import {MyCredits} from './credits/my-credits';
import {Notifications} from './notifications/notifications';
import {TelegramLink} from './telegram/telegram-link';
import {AdvisorDashboard} from './advisor/advisor-dashboard';
import {AdvisorRequests} from './advisor/advisor-requests';
import {roleGuard} from './auth/role.guard';

export const routes: Routes = [
  {path : "", component : Home},
  {path : "accounts", component : Accounts},
  {path : "bot", component : BotUi},
  // Espace client
  {path : "credits/new", component : CreditForm, canActivate : [roleGuard('CLIENT')]},
  {path : "credits", component : MyCredits, canActivate : [roleGuard('CLIENT')]},
  {path : "notifications", component : Notifications, canActivate : [roleGuard('CLIENT')]},
  {path : "telegram", component : TelegramLink, canActivate : [roleGuard('CLIENT')]},
  // Espace conseiller
  {path : "advisor/dashboard", component : AdvisorDashboard, canActivate : [roleGuard('CONSEILLER')]},
  {path : "advisor/requests", component : AdvisorRequests, canActivate : [roleGuard('CONSEILLER')]}
];
