import { ChangeDetectionStrategy, Component, computed, inject, input, resource, signal } from '@angular/core'
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { Router, RouterLink } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { VenueLayout } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { getErrorKey } from '../site-error'

@Component({
  selector: 'admin-site-layout-list',
  templateUrl: './site-layout-list.component.html',
  imports: [ReactiveFormsModule, RouterLink, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteLayoutListComponent {
  private service = inject(SiteService)
  private router = inject(Router)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly siteId = input.required<number>()
  readonly roomId = input.required<number>()

  private params = computed(() => ({ siteId: this.siteId(), roomId: this.roomId() }))
  private dataResource = resource({
    params: this.params,
    loader: (p) => toPromise(this.service.getLayouts(p.params.siteId, p.params.roomId), p.abortSignal)
  })

  readonly loading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error())
  readonly entries = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : []))
  readonly naming = signal<{ source?: VenueLayout } | undefined>(undefined)
  readonly confirming = signal<number | undefined>(undefined)
  readonly usage = signal(0)
  readonly processing = signal(false)
  readonly name = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)] })
  readonly fg = new FormGroup({ name: this.name })

  getLink(id: number) {
    return ['/site', this.siteId(), 'room', this.roomId(), 'layout', id]
  }

  startNaming(source?: VenueLayout) {
    this.name.reset(source ? this.translate.instant('site.layout.copyName', { name: source.name }).slice(0, 255) : '')
    this.confirming.set(undefined)
    this.naming.set({ source })
  }

  create() {
    if (this.name.invalid) {
      this.name.markAsTouched()
      return
    }
    const name = this.name.value.trim()
    const { siteId, roomId } = this.params()
    const source = this.naming()?.source
    const request$ = source
      ? this.service.copyLayout(siteId, roomId, source.id, name)
      : this.service.createLayout(siteId, roomId, { name, floorUrl: '', floorOpacity: null, floorScale: null, floorX: null, floorY: null, blocks: [] })
    this.execute(request$, 'site.layout.message.saveFailed', (plan) => this.router.navigate(this.getLink(plan.layout.id)))
  }

  setDefault(layout: VenueLayout) {
    this.execute(this.service.setDefaultLayout(this.siteId(), this.roomId(), layout.id), 'site.layout.message.saveFailed')
  }

  confirmDelete(layout: VenueLayout) {
    this.naming.set(undefined)
    this.execute(this.service.getLayoutUsage(this.siteId(), this.roomId(), layout.id), 'site.layout.message.deleteFailed', ({ events }) => {
      this.usage.set(events)
      this.confirming.set(layout.id)
    })
  }

  delete(layout: VenueLayout) {
    this.execute(this.service.deleteLayout(this.siteId(), this.roomId(), layout.id), 'site.layout.message.deleteFailed', () => {
      this.toast.success(this.translate.instant('site.layout.message.deleted'))
      this.confirming.set(undefined)
    })
  }

  reload() {
    this.dataResource.reload()
  }

  private execute<T>(request$: Observable<T>, failure: string, success?: (result: T) => void) {
    if (this.processing()) return
    this.processing.set(true)
    request$.subscribe({
      next: (result) => {
        this.processing.set(false)
        success?.(result)
        this.reload()
      },
      error: (error) => {
        this.processing.set(false)
        this.toast.error(this.translate.instant(getErrorKey(error, failure)))
      }
    })
  }
}
