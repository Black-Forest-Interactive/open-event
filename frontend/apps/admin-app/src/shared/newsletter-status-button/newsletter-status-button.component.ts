import { Component, computed, inject, input, ChangeDetectionStrategy } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { NewsletterStateService } from '../newsletter-state.service'

@Component({
  selector: 'admin-newsletter-status-button',
  imports: [MatButton, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager,
  template: `
    @if (toolbar()) {
      <button (click)="state.toggle()" class="toolbar-action" type="button">
        <mat-icon>{{ icon() }}</mat-icon>
        <span>{{ label() | translate }}</span>
      </button>
    } @else {
      <button (click)="state.toggle()" matButton="outlined" type="button">
        <mat-icon>{{ icon() }}</mat-icon>
        {{ label() | translate }}
      </button>
    }
  `
})
export class NewsletterStatusButtonComponent {
  readonly state = inject(NewsletterStateService)
  readonly toolbar = input(false)
  readonly icon = computed(() => (this.state.enabled() ? 'mark_email_read' : 'unsubscribe'))
  readonly label = computed(() => (this.state.enabled() ? 'newsletter.enabled' : 'newsletter.disabled'))
}
