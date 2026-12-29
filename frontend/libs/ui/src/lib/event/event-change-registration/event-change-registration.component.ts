import { Component, computed, DestroyRef, effect, inject, input, OnInit, resource, ChangeDetectionStrategy } from '@angular/core'
import { Audience, AudienceReadAPI, Category, CategoryReadAPI, EventInfo, EventVenueInfo, SeatSelection } from '@open-event/core'
import { FormBuilder, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'

import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInputModule } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'
import { MatSelectModule } from '@angular/material/select'
import { MatChipInputEvent, MatChipsModule } from '@angular/material/chips'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { MatIconModule } from '@angular/material/icon'
import { MatCheckbox } from '@angular/material/checkbox'
import { CategoryPickerComponent } from '../../category/category-picker/category-picker.component'
import { DEFAULT_TICKET_SETTINGS, getAdmissionOptions, getCancelOptions, getMaxOptions } from './ticket-settings.model'
import { getCapacity, getLayouts, getMode, isOverbooked, RegistrationMode } from './seat-selection.model'
import { EventLocationValue, getDefaultLayoutId, getVenue } from '../event-change-location/event-change-location.model'
import { takeUntilDestroyed } from '@angular/core/rxjs-interop'
import { StepperInputComponent } from '../../stepper-input/stepper-input.component'

@Component({
  selector: 'lib-event-change-registration',
  imports: [
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatChipsModule,
    MatIconModule,
    TranslatePipe,
    LoadingBarComponent,
    MatCheckbox,
    CategoryPickerComponent,
    StepperInputComponent
  ],
  templateUrl: './event-change-registration.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-change-registration.component.scss'
})
export class EventChangeRegistrationComponent implements OnInit {
  data = input<EventInfo>()
  hiddenFields = input<string[]>([])
  parent = input.required<FormGroup>()
  fg: FormGroup

  assignedVenue = input<EventVenueInfo | null>()
  readonly locked = computed(() => !!this.assignedVenue()?.placesBooked)
  readonly modes: { key: RegistrationMode; icon: string }[] = [
    { key: 'open', icon: 'groups' },
    { key: 'enabled', icon: 'confirmation_number' },
    { key: 'places', icon: 'event_seat' }
  ]
  readonly seatSelections: SeatSelection[] = ['OPTIONAL', 'REQUIRED']

  private destroyRef = inject(DestroyRef)

  categoryReadAPI = input.required<CategoryReadAPI>()
  audienceReadAPI = input.required<AudienceReadAPI>()

  categoryResource = resource({
    loader: (param) => {
      return toPromise(this.categoryReadAPI().getAllCategories(0, 100))
    }
  })

  audienceResource = resource({
    loader: (param) => {
      return toPromise(this.audienceReadAPI().getAllAudiences(0, 100))
    }
  })

  category = computed(this.categoryResource.value ?? undefined)
  allCategories = computed<Category[]>(() => this.category()?.content ?? [])
  allAudiences = computed<Audience[]>(() => this.audienceResource.value()?.content ?? [])
  loading = this.categoryResource.isLoading
  error = this.categoryResource.error

  private storedSettings = computed(() => this.data()?.registration?.ticketSettings ?? DEFAULT_TICKET_SETTINGS)
  readonly cancelOptions = computed(() => getCancelOptions(this.storedSettings().cancelMinutes))
  readonly admissionOptions = computed(() => getAdmissionOptions(this.storedSettings().admissionMinutes))
  readonly maxOptions = computed(() => getMaxOptions(this.storedSettings().maxPerRegistration))

  readonly minCapacity = computed(() => {
    const participants = this.data()?.registration?.participants ?? []
    const taken = participants.filter((p) => !p.waitingList).reduce((sum, p) => sum + p.size, 0)
    return Math.max(1, taken)
  })

  constructor() {
    const fb = inject(FormBuilder)

    this.fg = fb.group({
      maxGuestAmount: [5, Validators.required],
      interestedAllowed: [false, Validators.required],
      ticketsEnabled: [false, Validators.required],
      seatSelection: ['OFF'],
      ticketSettings: fb.group(DEFAULT_TICKET_SETTINGS),
      shared: [true, Validators.required],
      categories: [[]],
      audiences: [[]],
      tags: fb.control([])
    })

    effect(() => {
      const event = this.data()
      if (event) this.handleDataChanged(event)
    })

    effect(() => {
      const assigned = this.assignedVenue()
      if (assigned) this.fg.patchValue({ seatSelection: assigned.seatSelection })
    })
  }

  ngOnInit() {
    this.fg.setValidators((control) => (isOverbooked(this.location, control.value) ? { overbooked: true } : null))
    this.fg.updateValueAndValidity()
    this.parent().addControl('registration', this.fg)
    this.parent()
      .get('location')
      ?.valueChanges.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.fg.updateValueAndValidity())
  }

  get maxGuestAmount(): FormControl {
    return this.fg.get('maxGuestAmount') as FormControl
  }

  get ticketsEnabled(): FormControl {
    return this.fg.get('ticketsEnabled') as FormControl
  }

  get location(): EventLocationValue | undefined {
    return this.parent().get('location')?.value
  }

  get layoutId(): FormControl {
    return this.parent().get('location.layoutId') as FormControl
  }

  get layouts() {
    return getLayouts(this.location)
  }

  get capacity() {
    return getCapacity(this.location)
  }

  get mode(): RegistrationMode {
    return getMode(this.location, this.fg.value)
  }

  get categories(): FormControl {
    return this.fg.get('categories') as FormControl
  }

  get audiences(): FormControl {
    return this.fg.get('audiences') as FormControl
  }

  get tags(): FormControl {
    return this.fg.get('tags') as FormControl
  }

  isVisible(ctrl: string): boolean {
    return this.hiddenFields().find((x) => x == ctrl) == null
  }

  isModeVisible(mode: RegistrationMode): boolean {
    return mode !== 'places' || !!(this.location && getVenue(this.location))
  }

  isModeDisabled(mode: RegistrationMode): boolean {
    return mode === 'places' ? this.layouts.length === 0 : this.locked()
  }

  setMode(mode: RegistrationMode) {
    if (mode === this.mode) return
    const venue = this.location && getVenue(this.location)
    if (mode === 'places' && venue && this.layoutId.value === null) this.layoutId.setValue(getDefaultLayoutId(venue) ?? venue.layouts[0].id)
    this.fg.patchValue({ ticketsEnabled: mode !== 'open', seatSelection: mode === 'places' ? 'OPTIONAL' : 'OFF' })
  }

  toggleCategory(id: number) {
    const current = (this.categories.value as number[]) ?? []
    const updated = current.includes(id) ? current.filter((c) => c !== id) : [...current, id]
    this.categories.setValue(updated)
  }

  toggleAudience(id: number) {
    const current = (this.audiences.value as number[]) ?? []
    const updated = current.includes(id) ? current.filter((a) => a !== id) : [...current, id]
    this.audiences.setValue(updated)
  }

  addTag(event: MatChipInputEvent) {
    const value = (event.value || '').trim()
    if (value.length <= 0) return
    const t = this.tags
    if (value && t) {
      const data = t.value as string[]
      const index = data.indexOf(value)
      if (index < 0) data.push(value)
    }
    event.chipInput!.clear()
  }

  removeTag(tag: string) {
    const t = this.tags
    if (!t) return

    const index = (t.value as string[]).indexOf(tag)
    if (index >= 0) {
      ;(t.value as string[]).splice(index, 1)
    }
  }

  private handleDataChanged(info: EventInfo) {
    const registration = info.registration
    if (registration) {
      this.fg.setValue({
        ticketsEnabled: registration.registration.ticketsEnabled,
        seatSelection: this.fg.value.seatSelection,
        ticketSettings: registration.ticketSettings ?? DEFAULT_TICKET_SETTINGS,
        maxGuestAmount: registration.registration.maxGuestAmount,
        interestedAllowed: registration.registration.interestedAllowed,
        shared: info.share?.share.enabled ?? false,
        categories: info.categories.map((c) => c.id) ?? [],
        audiences: info.audiences?.map((a) => a.id) ?? [],
        tags: info.event.tags ?? []
      })
    }
  }
}
