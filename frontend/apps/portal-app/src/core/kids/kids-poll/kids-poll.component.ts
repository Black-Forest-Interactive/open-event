import { DatePipe, Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AppointmentAnswer, GroupAppointmentService, KidsPollInfo, KidsPollServiceInfo, KidsService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { map, Observable } from 'rxjs'
import { AccountAbsencesComponent } from '../../account/account-absences/account-absences.component'
import { KidsPollResultComponent } from '../kids-poll-result/kids-poll-result.component'
import { KidsPollServiceComponent } from '../kids-poll-service/kids-poll-service.component'
import { KidsPollStartComponent } from '../kids-poll-start/kids-poll-start.component'
import { getTime, isMissing, toDays } from '../kids-poll.util'

@Component({
  selector: 'portal-kids-poll',
  templateUrl: './kids-poll.component.html',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatIconButton,
    MatIcon,
    TranslatePipe,
    LoadingBarComponent,
    AccountAbsencesComponent,
    KidsPollResultComponent,
    KidsPollServiceComponent,
    KidsPollStartComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsPollComponent {
  private service = inject(KidsService)
  private appointmentService = inject(GroupAppointmentService)
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly groupId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { requireSync: true })
  private pollResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getPoll(p.params), p.abortSignal)
  })
  readonly poll = computed(() => (this.pollResource.hasValue() ? this.pollResource.value() : undefined))
  readonly loading = computed(() => this.pollResource.isLoading() && !this.poll())
  readonly failed = computed(() => !!this.pollResource.error())

  readonly services = computed(() => this.poll()?.services ?? [])
  readonly own = computed(() => this.services().filter((s) => s.ownAnswer))
  readonly unasked = computed(() => this.services().filter((s) => !s.asked).length)
  readonly asked = computed(() => this.services().filter((s) => s.asked))
  readonly open = computed(() => this.own().filter((s) => s.canAnswer && !s.ownAbsent && s.ownAnswer === 'OPEN').length)
  readonly starting = signal(false)
  readonly editingAbsences = signal(false)
  readonly asking = signal(false)
  readonly saving = signal<ReadonlySet<number>>(new Set())

  readonly showResult = linkedSignal<boolean, boolean>({ source: computed(() => !!this.poll() && this.own().length === 0), computation: (onlyResult) => onlyResult })
  readonly time = signal<string | undefined>(undefined)
  readonly onlyMissing = signal(false)
  readonly times = computed(() => [...new Set(this.asked().map(getTime))].sort())
  private filtered = computed(() => {
    const time = this.times().find((t) => t === this.time())
    return (services: KidsPollServiceInfo[]) => services.filter((s) => (!time || getTime(s) === time) && (!this.onlyMissing() || isMissing(s)))
  })
  readonly days = computed(() => toDays(this.filtered()(this.own())))
  readonly result = computed(() => this.filtered()(this.asked()))

  goBack() {
    this.location.back()
  }

  reload() {
    this.pollResource.reload()
  }

  handleStarted(poll: KidsPollInfo) {
    this.starting.set(false)
    this.pollResource.set(poll)
  }

  answer(service: KidsPollServiceInfo, value: AppointmentAnswer) {
    const id = service.appointmentId
    if (this.saving().has(id)) return
    this.setSaving(id, true)
    const answer = service.ownAnswer === value ? 'OPEN' : value
    this.appointmentService.answer(this.groupId(), id, { answer, reminder: null }).subscribe({
      next: () => {
        this.setSaving(id, false)
        this.pollResource.update((poll) => poll && { ...poll, services: poll.services.map((s) => (s.appointmentId === id ? { ...s, ownAnswer: answer } : s)) })
        this.pollResource.reload()
      },
      error: () => {
        this.setSaving(id, false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }

  askOpen() {
    this.send(this.service.askOpen(this.groupId()), 'kids.poll.message.asked')
  }

  notifyAssigned() {
    this.send(this.service.notifyAssigned(this.groupId()), 'kids.assign.sent')
  }

  private send(action: Observable<KidsPollInfo>, message: string) {
    if (this.asking()) return
    this.asking.set(true)
    action.subscribe({
      next: (poll) => {
        this.asking.set(false)
        this.pollResource.set(poll)
        this.toast.success(this.translate.instant(message))
      },
      error: () => {
        this.asking.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }

  private setSaving(id: number, value: boolean) {
    this.saving.update((ids) => new Set(value ? [...ids, id] : [...ids].filter((i) => i !== id)))
  }
}
