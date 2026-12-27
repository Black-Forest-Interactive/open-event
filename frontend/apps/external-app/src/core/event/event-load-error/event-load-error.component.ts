import { ChangeDetectionStrategy, Component, input, output } from '@angular/core'
import { HttpErrorResponse } from '@angular/common/http'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'

export function isNotFound(error: Error | undefined): boolean {
  const cause = error?.cause ?? error
  return cause instanceof HttpErrorResponse && cause.status === 404
}

@Component({
  selector: 'app-event-load-error',
  imports: [MatButton, MatIcon, TranslatePipe],
  templateUrl: './event-load-error.component.html',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventLoadErrorComponent {
  readonly notFound = input(false)
  readonly retry = output<void>()
}
