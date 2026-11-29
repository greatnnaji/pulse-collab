import { HttpErrorResponse } from '@angular/common/http';

/**
 * Turns a failed auth request into a message that blames the right thing: an
 * unreachable server shouldn't read as "check your credentials".
 */
export function authErrorMessage(error: unknown, fallback: string): string {
  const status = error instanceof HttpErrorResponse ? error.status : 0;

  if (status === 0 || status >= 500) {
    return "Can't reach the server right now. Please try again in a minute.";
  }
  if (status === 429) {
    return 'Too many attempts. Please wait a minute and try again.';
  }
  return fallback;
}
