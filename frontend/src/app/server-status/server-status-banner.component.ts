import { Component, inject } from '@angular/core';

import { ServerStatusService } from './server-status.service';

@Component({
  selector: 'app-server-status-banner',
  standalone: true,
  template: `
    @switch (status.state()) {
      @case ('waking') {
        <div class="banner" role="status" aria-live="polite">
          <span class="spinner" aria-hidden="true"></span>
          <span>
            <strong>Waking up the server…</strong>
            The free-tier backend sleeps when idle, so the first load can take up to a minute.
          </span>
        </div>
      }
      @case ('unreachable') {
        <div class="banner banner--error" role="alert">
          <span><strong>The server isn't responding.</strong> Please try again in a minute.</span>
          <button type="button" (click)="status.start()">Retry</button>
        </div>
      }
    }
  `,
  styles: `
    .banner {
      position: fixed;
      top: 0.75rem;
      left: 50%;
      transform: translateX(-50%);
      z-index: 1000;
      display: flex;
      align-items: center;
      gap: 0.7rem;
      width: min(36rem, calc(100vw - 2rem));
      padding: 0.75rem 1rem;
      border: 1px solid var(--border);
      border-radius: 12px;
      background: var(--surface);
      color: var(--text);
      box-shadow: var(--shadow);
      font-size: 0.88rem;
      line-height: 1.4;
    }

    .banner--error {
      border-color: color-mix(in srgb, var(--error) 55%, var(--border));
    }

    .banner--error span {
      flex: 1;
    }

    button {
      border: none;
      border-radius: 8px;
      padding: 0.45rem 0.8rem;
      font-weight: 700;
      cursor: pointer;
      color: #f8fffb;
      background: linear-gradient(135deg, var(--accent), var(--accent-2));
    }

    .spinner {
      flex: none;
      width: 1rem;
      height: 1rem;
      border: 2px solid var(--border);
      border-top-color: var(--accent);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }

    @keyframes spin {
      to {
        transform: rotate(360deg);
      }
    }

    @media (prefers-reduced-motion: reduce) {
      .spinner {
        animation-duration: 2.4s;
      }
    }
  `
})
export class ServerStatusBannerComponent {
  readonly status = inject(ServerStatusService);
}
