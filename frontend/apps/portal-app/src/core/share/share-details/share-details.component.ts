import { Component, computed, effect, inject, input, output, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { DomSanitizer } from '@angular/platform-browser'
import { Clipboard } from '@angular/cdk/clipboard'
import { download, toPromise } from '@open-event/shared'
import { EventInfo } from '@open-event/core'
import { EventPosterFormat, EventService } from '@open-event/portal'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { MatButtonModule } from '@angular/material/button'
import { MatButtonToggleModule } from '@angular/material/button-toggle'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { MatIcon } from '@angular/material/icon'
import { MatChipListbox, MatChipOption } from '@angular/material/chips'

@Component({
  selector: 'portal-share-details',
  templateUrl: './share-details.component.html',
  imports: [TranslatePipe, MatFormFieldModule, MatInput, MatButtonModule, MatButtonToggleModule, MatIcon, MatChipListbox, MatChipOption],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ShareDetailsComponent {
  private eventService = inject(EventService)
  private clipboard = inject(Clipboard)
  private sanitizer = inject(DomSanitizer)
  private toast = inject(HotToastService)
  private translateService = inject(TranslateService)

  info = input.required<EventInfo>()
  reloading = input(false)

  readonly activeTab = signal<'link' | 'poster'>('link')
  private posterTabOpened = signal(false)
  readonly formats: EventPosterFormat[] = ['A4', 'A5', 'SQUARE']
  readonly format = signal<EventPosterFormat>('A4')

  readonly share = computed(() => this.info().share)
  readonly active = computed(() => !!this.share()?.share?.enabled)
  readonly title = computed(() => this.info().event.title)
  readonly url = computed(() => this.share()?.url ?? '')
  readonly qrUrl = computed(() => `https://api.qrserver.com/v1/create-qr-code/?size=300x300&margin=0&qzone=1&data=${encodeURIComponent(this.url())}`)

  readonly whatsappHref = computed(() => `https://wa.me/?text=${encodeURIComponent(this.title() + ' – ' + this.url())}`)
  readonly mailHref = computed(() => `mailto:?subject=${encodeURIComponent(this.title())}&body=${encodeURIComponent(this.url())}`)

  private posterRequest = computed(() => (this.posterTabOpened() && this.active() ? { id: this.info().event.id, format: this.format() } : undefined))
  private posterResource = resource({
    params: this.posterRequest,
    loader: (p) => (p.params ? toPromise(this.eventService.exportEvent(p.params.id, p.params.format), p.abortSignal) : Promise.resolve(undefined))
  })
  readonly posterLoading = this.posterResource.isLoading
  readonly posterError = this.posterResource.error

  readonly posterObjectUrl = signal<string | undefined>(undefined)
  readonly posterImageUrl = computed(() => (this.format() === 'SQUARE' ? this.posterObjectUrl() : undefined))
  readonly posterPreviewUrl = computed(() => {
    const objectUrl = this.posterObjectUrl()
    return objectUrl ? this.sanitizer.bypassSecurityTrustResourceUrl(objectUrl) : undefined
  })

  closed = output<void>()

  constructor() {
    effect((onCleanup) => {
      const blob = this.posterResource.value()?.body
      const objectUrl = blob ? URL.createObjectURL(blob) : undefined
      this.posterObjectUrl.set(objectUrl)
      onCleanup(() => {
        if (objectUrl) URL.revokeObjectURL(objectUrl)
      })
    })
  }

  selectTab(tab: 'link' | 'poster') {
    this.activeTab.set(tab)
    if (tab === 'poster') this.posterTabOpened.set(true)
  }

  copyLink() {
    if (!this.url()) return
    this.clipboard.copy(this.url())
    this.translateService.get('event.message.linkCopied').subscribe((t) => this.toast.success(t))
  }

  reloadPoster() {
    this.posterResource.reload()
  }

  downloadPoster() {
    const response = this.posterResource.value()
    if (response) download(response)
  }
}
