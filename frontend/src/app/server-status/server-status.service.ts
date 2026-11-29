import { HttpClient } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';
import { Subscription, retry, timeout, timer } from 'rxjs';

import { environment } from '../../environments/environment';

export type ServerState = 'checking' | 'waking' | 'ready' | 'unreachable';

/**
 * Pings the backend's /health on load. The free-tier backend can sleep when idle and
 * take up to a minute to start, so after a few seconds without an answer the app shows
 * a "waking up" banner instead of looking broken.
 */
@Injectable({
  providedIn: 'root'
})
export class ServerStatusService {
  static readonly WAKING_AFTER_MS = 3_000;
  static readonly ATTEMPT_TIMEOUT_MS = 10_000;
  static readonly RETRY_DELAY_MS = 3_000;
  static readonly GIVE_UP_AFTER_MS = 90_000;

  // /health lives at the server root, next to /api.
  private readonly healthUrl = `${environment.apiBaseUrl.replace(/\/api\/?$/, '')}/health`;

  readonly state = signal<ServerState>('checking');

  private check?: Subscription;
  private wakingTimer?: Subscription;

  constructor(private readonly http: HttpClient) {}

  start(): void {
    this.check?.unsubscribe();
    this.wakingTimer?.unsubscribe();
    this.state.set('checking');

    this.wakingTimer = timer(ServerStatusService.WAKING_AFTER_MS).subscribe(() => {
      if (this.state() === 'checking') {
        this.state.set('waking');
      }
    });

    this.check = this.http
      .get(this.healthUrl)
      .pipe(
        timeout(ServerStatusService.ATTEMPT_TIMEOUT_MS),
        retry({ delay: ServerStatusService.RETRY_DELAY_MS }),
        timeout({ first: ServerStatusService.GIVE_UP_AFTER_MS })
      )
      .subscribe({
        next: () => this.finish('ready'),
        error: () => this.finish('unreachable')
      });
  }

  private finish(state: ServerState): void {
    this.wakingTimer?.unsubscribe();
    this.state.set(state);
  }
}
