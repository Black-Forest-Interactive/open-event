import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatButtonToggleModule } from '@angular/material/button-toggle'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { ActivatedRoute, Router } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { VenueLayoutBlockType, VenueLayoutPlan } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { BoardComponent, BoardToolbarActions } from '../../../shared/board/board.component'
import { SiteLayoutBlockComponent } from '../site-layout-block/site-layout-block.component'
import { SiteLayoutFloorComponent } from '../site-layout-floor/site-layout-floor.component'
import { SiteLayoutPreviewComponent } from '../site-layout-preview/site-layout-preview.component'
import { getErrorKey } from '../site-error'
import { createBlock, getCapacity, isValidBlock, LayoutDraftBlock, LayoutFloor, moveBlock, toDraft, toRequest } from './site-layout.model'

@Component({
  selector: 'admin-site-layout',
  templateUrl: './site-layout.component.html',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatButtonToggleModule,
    SiteLayoutFloorComponent,
    MatIconButton,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    TranslatePipe,
    BoardComponent,
    BoardToolbarActions,
    SiteLayoutBlockComponent,
    SiteLayoutPreviewComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  host: { '(window:beforeunload)': 'handleUnload($event)' }
})
export class SiteLayoutComponent {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private router = inject(Router)
  private params = inject(ActivatedRoute).snapshot.paramMap
  private leave?: (value: boolean) => void

  private readonly siteId = Number(this.params.get('siteId'))
  private readonly roomId = Number(this.params.get('roomId'))
  private readonly layoutId = Number(this.params.get('id'))

  private dataResource = resource({
    loader: (p) => toPromise(this.service.getLayout(this.siteId, this.roomId, this.layoutId), p.abortSignal)
  })

  readonly loading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error())
  readonly plan = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))
  readonly name = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)] })
  private nameValue = toSignal(this.name.valueChanges, { initialValue: '' })
  readonly blocks = signal<LayoutDraftBlock[]>([])
  readonly floor = signal<LayoutFloor>({ floorUrl: '', floorOpacity: null, floorScale: null, floorX: null, floorY: null })
  readonly view = signal<'seats' | 'floor'>('seats')
  readonly opened = signal<number | undefined>(undefined)
  readonly validate = signal(false)
  readonly processing = signal(false)
  readonly leaving = signal(false)
  readonly capacity = computed(() => getCapacity(this.blocks()))
  readonly dirty = computed(() => {
    const plan = this.plan()
    if (!plan) return false
    return JSON.stringify(toRequest(this.nameValue(), this.floor(), this.blocks())) !== JSON.stringify(toRequest(plan.layout.name, plan.layout, toDraft(plan)))
  })

  constructor() {
    effect(() => {
      const plan = this.plan()
      if (plan) this.reset(plan)
    })
  }

  canLeave(): boolean | Promise<boolean> {
    this.decide(false)
    if (!this.dirty()) return true
    this.leaving.set(true)
    return new Promise((resolve) => (this.leave = resolve))
  }

  decide(value: boolean) {
    this.leaving.set(false)
    this.leave?.(value)
    this.leave = undefined
  }

  handleUnload(event: BeforeUnloadEvent) {
    if (this.dirty()) event.preventDefault()
  }

  back() {
    this.router.navigate(['/site'], { queryParams: { site: this.siteId, room: this.roomId } })
  }

  reload() {
    this.dataResource.reload()
  }

  toggle(key: number) {
    this.opened.update((value) => (value === key ? undefined : key))
  }

  add(type: VenueLayoutBlockType) {
    const number = this.blocks().filter((b) => b.type === type).length + 1
    const block = createBlock(this.blocks(), type, this.translate.instant(`site.layout.block.name.${type}`, { number }))
    this.blocks.update((blocks) => [...blocks, block])
    this.opened.set(block.key)
    if (type === 'STAGE') this.view.set('floor')
  }

  change(block: LayoutDraftBlock) {
    this.blocks.update((blocks) => blocks.map((b) => (b.key === block.key ? block : b)))
  }

  move(index: number, step: number) {
    this.blocks.update((blocks) => moveBlock(blocks, index, step))
  }

  remove(key: number) {
    this.blocks.update((blocks) => blocks.filter((b) => b.key !== key))
  }

  save() {
    const plan = this.plan()
    if (!plan || this.processing()) return
    const invalid = this.blocks().find((b) => !isValidBlock(b))
    if (invalid || this.name.invalid) {
      this.name.markAsTouched()
      this.validate.set(true)
      if (invalid) this.opened.set(invalid.key)
      this.toast.error(this.translate.instant('site.message.invalid'))
      return
    }
    this.processing.set(true)
    this.service.updateLayout(this.siteId, this.roomId, this.layoutId, toRequest(this.name.value, this.floor(), this.blocks())).subscribe({
      next: (result) => {
        this.processing.set(false)
        this.validate.set(false)
        this.dataResource.set(result)
        this.toast.success(this.translate.instant('site.layout.message.saved'))
      },
      error: (error) => {
        this.processing.set(false)
        this.toast.error(this.translate.instant(getErrorKey(error, 'site.layout.message.saveFailed')))
      }
    })
  }

  private reset(plan: VenueLayoutPlan) {
    this.name.setValue(plan.layout.name)
    this.floor.set(plan.layout)
    this.blocks.update((blocks) => toDraft(plan, blocks))
  }
}
