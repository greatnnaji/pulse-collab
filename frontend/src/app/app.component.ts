import { Component, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { ServerStatusBannerComponent } from './server-status/server-status-banner.component';
import { ServerStatusService } from './server-status/server-status.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, ServerStatusBannerComponent],
  template: '<app-server-status-banner /><router-outlet />'
})
export class AppComponent implements OnInit {
  constructor(private readonly serverStatus: ServerStatusService) {}

  ngOnInit(): void {
    this.serverStatus.start();
  }
}
