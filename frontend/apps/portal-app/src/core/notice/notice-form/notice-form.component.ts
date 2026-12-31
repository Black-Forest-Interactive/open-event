import { Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { ActivatedRoute, Router } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { NoticeCategory, NoticeKind, NoticePriceType } from '@open-event/core'
import { NoticeChangeRequest, NoticeService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { NoticeCardComponent } from '../notice-card/notice-card.component'
import { NOTICE_CATEGORIES } from '../notice.util'

const PRICED: NoticePriceType[] = ['FIXED', 'NEGOTIABLE']

@Component({
  selector: 'portal-notice-form',
  templateUrl: './notice-form.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, TranslatePipe, LoadingBarComponent, NoticeCardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class NoticeFormComponent {
  private service = inject(NoticeService)
  private router = inject(Router)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id')) || undefined
  readonly kinds: NoticeKind[] = ['OFFER', 'SEARCH']
  readonly categories = NOTICE_CATEGORIES
  readonly priceTypes = ['FREE', 'FIXED', 'NEGOTIABLE', 'EXCHANGE'] satisfies NoticePriceType[]

  private noticeResource = resource({
    loader: (p) => (this.id ? toPromise(this.service.getNotice(this.id), p.abortSignal) : Promise.resolve(undefined))
  })

  private accessResource = resource({
    loader: (p) => toPromise(this.service.getAccess(), p.abortSignal)
  })
  readonly sites = computed(() => (this.accessResource.hasValue() ? this.accessResource.value().sites : undefined))

  readonly fg = inject(FormBuilder).nonNullable.group({
    siteId: new FormControl<number | null>(null, Validators.required),
    kind: ['OFFER' as NoticeKind],
    category: ['GIVE_AWAY' as NoticeCategory],
    title: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(50)]],
    description: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(2000)]],
    priceType: new FormControl<NoticePriceType | null>(null),
    price: new FormControl<number | null>(null, [Validators.required, Validators.min(1), Validators.max(1_000_000), Validators.pattern(/^\d+$/)]),
    place: ['', [Validators.maxLength(255)]],
    phone: ['', [Validators.maxLength(255)]]
  })
  readonly value = toSignal(this.fg.valueChanges)
  readonly preview = computed<Omit<NoticeChangeRequest, 'siteId'>>(() => {
    this.value()
    return this.fg.getRawValue()
  })
  readonly priced = computed(() => isPriced(this.preview().priceType))
  readonly loading = computed(() => this.noticeResource.isLoading() || this.accessResource.isLoading())
  readonly failed = computed(() => !!this.noticeResource.error() || !!this.accessResource.error() || (this.noticeResource.hasValue() && !this.noticeResource.value()?.own))
  readonly saving = signal(false)

  constructor() {
    this.setPriceType(null)
    effect(() => this.selectSite())
    effect(() => {
      const notice = this.noticeResource.hasValue() ? this.noticeResource.value() : undefined
      if (!notice) return
      const { kind, category, title, description, price, place, phone } = notice
      this.fg.patchValue({ kind, category, title, description, price, place, phone })
      this.setPriceType(notice.priceType)
    })
  }

  private selectSite() {
    const sites = this.sites()
    if (!sites || this.noticeResource.isLoading()) return
    const siteId = this.noticeResource.hasValue() ? this.noticeResource.value()?.siteId : undefined
    const selected = sites.find((s) => s.id === siteId) ?? (sites.length === 1 ? sites[0] : undefined)
    this.fg.controls.siteId.setValue(selected?.id ?? null)
  }

  setPriceType(type: NoticePriceType | null) {
    if (isPriced(type)) this.fg.controls.price.enable()
    else this.fg.controls.price.disable()
    this.fg.controls.priceType.setValue(type)
  }

  goBack() {
    this.location.back()
  }

  save() {
    if (this.saving()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    if (!value.siteId) return
    const request: NoticeChangeRequest = { ...value, siteId: value.siteId, price: isPriced(value.priceType) ? value.price : null }
    this.saving.set(true)
    const saved$ = this.id ? this.service.updateNotice(this.id, request) : this.service.createNotice(request)
    saved$.subscribe({
      next: (notice) => {
        this.saving.set(false)
        this.toast.success(this.translate.instant('notice.message.saved'))
        this.router.navigate(['/notice/own'], { queryParams: { notice: notice.id }, replaceUrl: true }).then()
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}

function isPriced(type: NoticePriceType | null): boolean {
  return !!type && PRICED.includes(type)
}
