import {Injectable, signal} from '@angular/core';
import Keycloak from 'keycloak-js';
import {KEYCLOAK_CONFIG} from '../config';

export interface UserProfile {
  username: string;
  name: string;
  roles: string[];
}

/** Connexion OpenID Connect avec Keycloak (flux Authorization Code + PKCE). */
@Injectable({providedIn: 'root'})
export class AuthService {
  private keycloak = new Keycloak(KEYCLOAK_CONFIG);
  readonly profile = signal<UserProfile | null>(null);

  /** Appelé au démarrage : redirige vers la page de connexion Keycloak si besoin. */
  async init(): Promise<void> {
    const authenticated = await this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false
    });
    if (authenticated) {
      const token: any = this.keycloak.tokenParsed ?? {};
      this.profile.set({
        username: token.preferred_username ?? '',
        name: token.name ?? token.preferred_username ?? '',
        roles: token.realm_access?.roles ?? []
      });
    }
  }

  hasRole(role: string): boolean {
    return this.profile()?.roles.includes(role) ?? false;
  }

  /** Renvoie un token valide (rafraîchi s'il expire dans moins de 30 secondes). */
  async getToken(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token ?? '';
  }

  logout(): void {
    this.keycloak.logout({redirectUri: window.location.origin});
  }
}
