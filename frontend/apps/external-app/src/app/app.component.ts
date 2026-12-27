import { Component, computed, inject, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { RouterModule } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { toPromise } from '@open-event/shared'
import { SettingsService } from '@open-event/external'
import { AppFooterComponent, AppToolbarComponent } from '@open-event/ui'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu'

@Component({
  imports: [RouterModule, AppToolbarComponent, AppFooterComponent, MatIconButton, MatIcon, MatMenu, MatMenuItem, MatMenuTrigger, TranslatePipe],
  selector: 'app-root',
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './app.component.html'
})
export class AppComponent {
  private translate = inject(TranslateService)
  readonly currentLang = signal(this.translate.currentLang() ?? this.translate.fallbackLang())
  private settings = inject(SettingsService)
  private titleResource = resource({
    loader: (p) => toPromise(this.settings.getTitle(), p.abortSignal)
  })
  readonly title = computed(() => (this.titleResource.hasValue() ? this.titleResource.value().text : ''))
  private portalUrlResource = resource({
    loader: (p) => toPromise(this.settings.getPortalUrl(), p.abortSignal)
  })
  readonly portalUrl = computed(() => (this.portalUrlResource.hasValue() ? this.portalUrlResource.value().url : ''))

  setLang(lang: string) {
    this.translate.use(lang)
    this.currentLang.set(lang)
  }
}
