import { Component, computed, effect, inject, input, OnInit, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { Address, AddressReadAPI, EventInfo, EventVenueInfo, EventVenueOption, EventVenueReadAPI } from '@open-event/core'
import { FormBuilder, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, Validators, AbstractControl } from '@angular/forms'

import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInputModule } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe } from '@ngx-translate/core'
import { MatRadioModule } from '@angular/material/radio'
import { MatCheckboxModule } from '@angular/material/checkbox'
import { toPromise } from '@open-event/shared'
import { AddressMode, getDefaultLayoutId, isGroupMissing, mergeVenueOptions } from './event-change-location.model'

const ADDRESS_CONTROLS = ['street', 'streetNumber', 'zip', 'city', 'country', 'additionalInfo']
const MINUTES = [Validators.min(0), Validators.max(1440), Validators.pattern(/^\d*$/)]

function norm(s: string | null | undefined): string {
  return (s ?? '').toLowerCase().trim()
}

function requireVenue(control: AbstractControl): ValidationErrors | null {
  const value = control.value
  if (value.addressMode === 'venue' && !value.venue) return { venue: true }
  return isGroupMissing(value) ? { group: true } : null
}

@Component({
  selector: 'lib-event-change-location',
  imports: [ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatSelectModule, TranslatePipe, MatRadioModule, MatCheckboxModule],
  templateUrl: './event-change-location.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-change-location.component.scss'
})
export class EventChangeLocationComponent implements OnInit {
  data = input<EventInfo>()
  hiddenFields = input<string[]>([])
  parent = input.required<FormGroup>()
  fg: FormGroup

  addressReadAPI = input.required<AddressReadAPI>()
  addressResource = resource({
    loader: (param) => {
      return toPromise(this.addressReadAPI().getAllAddresses(0, 100))
    }
  })
  addresses = computed(() => this.addressResource.value()?.content ?? [])
  loading = this.addressResource.isLoading
  error = this.addressResource.error

  venueReadAPI = input<EventVenueReadAPI>()
  assignedVenue = input<EventVenueInfo | null>()
  private venueResource = resource({
    params: () => this.venueReadAPI(),
    loader: (p) => toPromise(p.params.getVenueOptions(), p.abortSignal)
  })
  readonly venues = computed(() => mergeVenueOptions(this.venueResource.hasValue() ? this.venueResource.value() : [], this.assignedVenue()))
  private selectedVenueId = signal<number | undefined>(undefined)
  readonly selectedVenue = computed(() => this.venues().find((v) => v.venue.id === this.selectedVenueId()))

  readonly hasPlaces = computed(() => this.addresses().length > 0 || this.venues().length > 0)

  private selectedAddressId = signal<number | undefined>(undefined)
  readonly selectedAddress = computed(() => this.addresses().find((a) => a.id === this.selectedAddressId()))

  constructor() {
    const fb = inject(FormBuilder)

    this.fg = fb.group(
      {
        city: ['', Validators.required],
        country: ['Deutschland', Validators.required],
        street: ['', Validators.required],
        streetNumber: ['', Validators.required],
        zip: ['', Validators.required],
        additionalInfo: [''],
        addressMode: ['new'],
        saveAddress: [true],
        venue: [null],
        layoutId: [null],
        groupId: [null],
        setupMinutes: [0, MINUTES],
        teardownMinutes: [0, MINUTES]
      },
      { validators: requireVenue }
    )

    effect(() => {
      const event = this.data()
      if (event) this.handleDataChanged(event)
    })

    effect(() => {
      const addresses = this.addresses()
      const info = this.data()
      if (addresses.length === 0 || this.addressMode.dirty || this.assignedVenue()) return

      if (!info) {
        this.addressMode.setValue('saved')
        const preferred = this.getPreferredAddress()
        if (preferred) this.selectAddress(preferred)
      } else {
        const loc = info.location
        if (loc) {
          const match = addresses.find(
            (a) => norm(a.street) === norm(loc.street) && norm(a.streetNumber) === norm(loc.streetNumber) && norm(a.zip) === norm(loc.zip) && norm(a.city) === norm(loc.city)
          )
          if (match) {
            this.addressMode.setValue('saved')
            this.selectAddress(match)
          }
        }
      }
    })

    effect(() => this.fg.patchValue({ venue: this.selectedVenue() ?? null }))

    effect(() => {
      const assigned = this.assignedVenue()
      if (!assigned || this.addressMode.dirty) return
      this.selectedVenueId.set(assigned.venue.id)
      this.fg.patchValue({
        addressMode: 'venue',
        layoutId: assigned.layout?.id ?? null,
        groupId: assigned.booking?.groupId ?? null,
        setupMinutes: assigned.setupMinutes,
        teardownMinutes: assigned.teardownMinutes
      })
      this.updateAddressControls('venue')
    })
  }

  get addressMode(): FormControl {
    return this.fg.get('addressMode') as FormControl
  }

  get selectedPlace(): Address | EventVenueOption | 'new' | undefined {
    if (this.addressMode.value === 'venue') return this.selectedVenue()
    return this.addressMode.value === 'saved' ? this.selectedAddress() : 'new'
  }

  ngOnInit() {
    this.parent().addControl('location', this.fg)
    this.addressResource.reload()
  }

  handleAddressSelected(address: Address) {
    this.changeMode('saved')
    this.selectAddress(address)
  }

  handleVenueSelected(option: EventVenueOption) {
    this.changeMode('venue')
    this.selectVenue(option)
  }

  handleNewSelected() {
    if (this.addressMode.value === 'saved') this.fg.patchValue({ street: '', streetNumber: '', zip: '', city: '', country: 'Deutschland', additionalInfo: '' })
    this.changeMode('new')
  }

  isVisible(ctrl: string): boolean {
    return this.hiddenFields().find((x) => x == ctrl) == null
  }

  private changeMode(mode: AddressMode) {
    this.addressMode.setValue(mode)
    this.addressMode.markAsDirty()
    this.updateAddressControls(mode)
  }

  private getPreferredAddress(): Address | undefined {
    return this.addresses().find((a) => a.standard) ?? this.addresses()[0]
  }

  private updateAddressControls(mode: AddressMode) {
    ADDRESS_CONTROLS.map((name) => this.fg.get(name)).forEach((control) => (mode === 'venue' ? control?.disable() : control?.enable()))
  }

  private selectVenue(option: EventVenueOption) {
    this.selectedVenueId.set(option.venue.id)
    const groupId = option.groups.find((g) => g.id === this.fg.value.groupId)?.id ?? null
    this.fg.patchValue({ venue: option, layoutId: getDefaultLayoutId(option), groupId })
  }

  private selectAddress(address: Address) {
    this.selectedAddressId.set(address.id)
    this.fg.patchValue({
      street: address.street,
      streetNumber: address.streetNumber,
      zip: address.zip,
      city: address.city,
      country: address.country,
      additionalInfo: address.additionalInfo
    })
  }

  private handleDataChanged(info: EventInfo) {
    const location = info.location
    if (location) {
      this.fg.patchValue({
        city: location.city ?? '',
        country: location.country ?? '',
        street: location.street ?? '',
        streetNumber: location.streetNumber ?? '',
        zip: location.zip ?? '',
        additionalInfo: location.additionalInfo ?? '',
        saveAddress: false
      })
    }
  }
}
