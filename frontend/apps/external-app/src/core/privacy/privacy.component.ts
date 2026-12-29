import { ChangeDetectionStrategy, Component, computed, inject, resource } from '@angular/core'
import { TranslatePipe } from '@ngx-translate/core'
import { SettingsService } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'

@Component({
  selector: 'app-privacy',
  imports: [TranslatePipe, LoadingBarComponent],
  templateUrl: './privacy.component.html',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class PrivacyComponent {
  private service = inject(SettingsService)
  private termsResource = resource({
    loader: (p) => toPromise(this.service.getTerms(), p.abortSignal)
  })
  readonly loading = this.termsResource.isLoading
  readonly failed = computed(() => !!this.termsResource.error())
  readonly terms = computed(() => (this.termsResource.hasValue() ? this.termsResource.value().text : ''))

  reload() {
    this.termsResource.reload()
  }
}
