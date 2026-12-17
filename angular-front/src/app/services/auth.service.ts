import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';

export type Role = 'CLIENT' | 'CONSEILLER';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private keycloak = new Keycloak({
    url: 'http://localhost:8180',
    realm: 'ebank',
    clientId: 'ebank-angular',
  });

  /** Redirige vers la page de connexion Keycloak si la session n'est pas ouverte. */
  init() {
    return this.keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
  }

  get username(): string {
    return this.keycloak.tokenParsed?.['preferred_username'] ?? '';
  }

  /** Sert seulement à l'affichage : les droits sont vérifiés par les services. */
  hasRole(role: Role) {
    return this.keycloak.hasRealmRole(role);
  }

  /** Jeton valable encore au moins 30 secondes. */
  async getToken(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token!;
  }

  logout() {
    return this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
