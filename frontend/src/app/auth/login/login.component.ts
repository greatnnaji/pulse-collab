import { Component, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { catchError, map, of, switchMap } from 'rxjs';

import { AuthService } from '../auth.service';
import { GroupService } from '../../groups/group.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  readonly submitAttempted = signal(false);
  readonly isSubmitting = signal(false);
  readonly submitError = signal<string | null>(null);
  readonly submitSuccess = signal<string | null>(null);

  readonly form = this.formBuilder.nonNullable.group({
    usernameOrEmail: ['', [Validators.required, Validators.minLength(3)]],
    password: ['', [Validators.required, Validators.minLength(8)]]
  });

  constructor(
    private readonly formBuilder: FormBuilder,
    private readonly authService: AuthService,
    private readonly groupService: GroupService,
    private readonly router: Router
  ) {}

  onSubmit(): void {
    this.submitAttempted.set(true);
    this.submitError.set(null);
    this.submitSuccess.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.authService.login(this.form.getRawValue()).subscribe({
      next: () => {
        this.submitSuccess.set('Login successful.');
        this.router.navigateByUrl('/app');
      },
      error: () => {
        this.submitError.set('Login failed. Please check your credentials and try again.');
        this.isSubmitting.set(false);
      },
      complete: () => this.isSubmitting.set(false)
    });
  }

  onTryDemo(): void {
    this.submitError.set(null);
    this.submitSuccess.set(null);
    this.isSubmitting.set(true);
    this.authService.demoLogin().pipe(
      // Open the demo team's chat directly instead of the empty dashboard.
      switchMap(() => this.groupService.getGroups().pipe(
        map((groups) => (groups.length ? `/app/groups/${groups[0].id}/messages` : '/app')),
        catchError(() => of('/app'))
      ))
    ).subscribe({
      next: (url) => this.router.navigateByUrl(url),
      error: (err) => {
        this.submitError.set(
          err?.status === 429
            ? 'Too many attempts. Please wait a minute and try again.'
            : 'The demo is unavailable right now. Please try again shortly.'
        );
        this.isSubmitting.set(false);
      },
      complete: () => this.isSubmitting.set(false)
    });
  }

  hasError(controlName: 'usernameOrEmail' | 'password'): boolean {
    const control = this.form.controls[controlName];
    return control.invalid && (control.touched || this.submitAttempted());
  }
}
