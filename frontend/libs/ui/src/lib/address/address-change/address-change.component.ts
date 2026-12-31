import { Component, inject, input, OnInit, output, ChangeDetectionStrategy } from '@angular/core'
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms'
import { Address, AddressChangeRequest } from '@open-event/core'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'

@Component({
  selector: 'lib-address-change',
  imports: [FormsModule, MatFormField, MatInput, MatLabel, ReactiveFormsModule, TranslatePipe],
  templateUrl: './address-change.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './address-change.component.scss'
})
export class AddressChangeComponent implements OnInit {
  data = input<Address>()
  request = output<AddressChangeRequest>()

  fg: FormGroup

  constructor() {
    const fb = inject(FormBuilder)

    this.fg = fb.group({
      name: ['', Validators.maxLength(255)],
      street: ['', Validators.required],
      streetNumber: ['', Validators.required],
      zip: ['', Validators.required],
      city: ['', Validators.required],
      country: ['Deutschland', Validators.required],
      additionalInfo: [''],
      lat: [0],
      lon: [0]
    })
  }

  ngOnInit() {
    const address = this.data()
    if (address) this.handleDataChanged(address)
  }

  submit() {
    if (!this.fg.valid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.value
    const request = value as AddressChangeRequest
    this.request.emit(request)
  }

  private handleDataChanged(address: Address) {
    this.fg.get('name')?.setValue(address.name)
    this.fg.get('street')?.setValue(address.street)
    this.fg.get('streetNumber')?.setValue(address.streetNumber)
    this.fg.get('zip')?.setValue(address.zip)
    this.fg.get('city')?.setValue(address.city)
    this.fg.get('country')?.setValue(address.country)
    this.fg.get('additionalInfo')?.setValue(address.additionalInfo)
    this.fg.get('lat')?.setValue(address.lat)
    this.fg.get('lon')?.setValue(address.lon)
  }
}
