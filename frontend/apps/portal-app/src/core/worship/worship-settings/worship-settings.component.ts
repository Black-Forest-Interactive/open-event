import { Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, effect, inject, linkedSignal, resource, signal, untracked } from '@angular/core'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { ActivatedRoute } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { WorshipRecipient, WorshipService, WorshipSettings } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { toTime } from '../../song/program/program.util'

const MAX_DAYS = 14
const MAX_RECIPIENTS = 20
const DEFAULT_DAYS = 3
const EMAIL = /^\s*[^\s@,;<>"]+@[^\s@,;<>"]+\.[^\s@,;<>"]+\s*$/

@Component({
  selector: 'portal-worship-settings',
  templateUrl: './worship-settings.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, MatSlideToggle, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class WorshipSettingsComponent {
  private service = inject(WorshipService)
  private fb = inject(FormBuilder).nonNullable
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private wantedId = Number(inject(ActivatedRoute).snapshot.queryParamMap.get('site'))

  readonly days = Array.from({ length: MAX_DAYS + 1 }, (_, i) => i)
  readonly maxRecipients = MAX_RECIPIENTS
  readonly saving = signal(false)
  readonly recipients = signal<WorshipRecipient[]>([])

  readonly fg = this.fb.group({
    automatic: false,
    sendDays: DEFAULT_DAYS,
    sendTime: ['', Validators.required]
  })
  readonly recipient = this.fb.group({
    email: ['', [Validators.required, Validators.pattern(EMAIL), Validators.maxLength(255)]],
    name: ['', Validators.maxLength(255)]
  })

  private siteResource = resource({
    loader: (p) => toPromise(this.service.getSites(), p.abortSignal)
  })
  readonly sites = computed(() => (this.siteResource.hasValue() ? this.siteResource.value().filter((s) => s.canManage) : []))
  readonly siteId = linkedSignal(() => (this.sites().find((s) => s.id === this.wantedId) ?? this.sites().at(0))?.id)
  private settingsResource = resource({
    params: this.siteId,
    loader: (p) => toPromise(this.service.getSettings(p.params), p.abortSignal)
  })
  readonly settings = computed(() => (this.settingsResource.hasValue() ? this.settingsResource.value() : undefined))
  readonly loading = computed(() => this.siteResource.isLoading() || this.settingsResource.isLoading())
  readonly siteControl = new FormControl<number | null>(null)

  constructor() {
    effect(() => {
      const settings = this.settings()
      if (settings) untracked(() => this.fillForm(settings))
    })
    effect(() => this.siteControl.setValue(this.siteId() ?? null))
  }

  goBack() {
    this.location.back()
  }

  addRecipient(): boolean {
    const email = this.recipient.controls.email.value.trim().toLowerCase()
    if (this.recipients().some((r) => r.email === email)) this.recipient.controls.email.setErrors({ duplicate: true })
    if (this.recipient.invalid) {
      this.recipient.markAllAsTouched()
      return false
    }
    this.recipients.update((recipients) => [...recipients, { email, name: this.recipient.controls.name.value.trim() }])
    this.recipient.reset()
    return true
  }

  removeRecipient(recipient: WorshipRecipient) {
    this.recipients.update((recipients) => recipients.filter((r) => r !== recipient))
  }

  save() {
    const siteId = this.siteId()
    if (this.saving() || !siteId) return
    const { email, name } = this.recipient.getRawValue()
    const added = !(email.trim() || name.trim()) || this.addRecipient()
    if (!added || this.fg.invalid) {
      this.fg.markAllAsTouched()
      this.toast.error(this.translate.instant('group.message.invalid'))
      return
    }
    const { automatic, sendDays, sendTime } = this.fg.getRawValue()
    this.saving.set(true)
    this.service.updateSettings(siteId, { sendDays: automatic ? sendDays : null, sendTime, recipients: this.recipients() }).subscribe({
      next: (settings) => {
        this.saving.set(false)
        this.settingsResource.set(settings)
        this.toast.success(this.translate.instant('worship.settings.saved'))
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }

  private fillForm(settings: WorshipSettings) {
    this.fg.reset({ automatic: settings.sendDays !== null, sendDays: settings.sendDays ?? DEFAULT_DAYS, sendTime: toTime(settings.sendTime) })
    this.recipient.reset()
    this.recipients.set(settings.recipients)
  }
}
