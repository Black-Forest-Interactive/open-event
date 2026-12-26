import { Component, computed, effect, inject, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { ProfileChangeRequest } from '@open-event/core'
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatOption, MatSelect } from '@angular/material/select'
import { MatButton } from '@angular/material/button'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountService } from '@open-event/portal'
import { AvatarComponent } from '@open-event/ui'

@Component({
  selector: 'portal-account-profile',
  imports: [TranslatePipe, MatIcon, ReactiveFormsModule, MatInput, MatFormField, MatLabel, MatSelect, MatOption, MatButton, LoadingBarComponent, AvatarComponent],
  templateUrl: './account-profile.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './account-profile.component.scss'
})
export class AccountProfileComponent {
  readonly editMode = signal(false)
  private service = inject(AccountService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)
  private fb = inject(FormBuilder)
  readonly fg: FormGroup = this.fb.group({
    email: this.fb.control('', Validators.email),
    phone: this.fb.control(''),
    mobile: this.fb.control(''),
    firstName: this.fb.control('', Validators.required),
    lastName: this.fb.control('', Validators.required),
    dateOfBirth: this.fb.control(''),
    gender: this.fb.control(''),
    profilePicture: this.fb.control(''),
    website: this.fb.control(''),
    language: this.fb.control('')
  })
  private profileResource = resource({
    loader: (p) => toPromise(this.service.getProfile(), p.abortSignal)
  })
  readonly profile = this.profileResource.value
  readonly loading = this.profileResource.isLoading
  readonly details = computed(() => {
    const d = this.profile()
    return [
      { label: 'profile.phone', value: d?.phone },
      { label: 'profile.mobile', value: d?.mobile },
      { label: 'profile.dateOfBirth', value: d?.dateOfBirth },
      { label: 'profile.gender', value: d?.gender },
      { label: 'profile.profilePicture', value: d?.profilePicture },
      { label: 'profile.website', value: d?.website }
    ]
  })

  constructor() {
    effect(() => {
      const d = this.profile()
      if (!d) return
      this.fg.setValue({
        email: d.email,
        phone: d.phone,
        mobile: d.mobile,
        firstName: d.firstName,
        lastName: d.lastName,
        dateOfBirth: d.dateOfBirth,
        gender: d.gender,
        profilePicture: d.profilePicture,
        website: d.website,
        language: d.language
      })
      this.translate.use(d.language)
    })
  }

  save() {
    if (this.fg.dirty) {
      const request = this.fg.value as ProfileChangeRequest
      this.service.updateProfile(request).subscribe({
        next: (d) => {
          this.profileResource.set(d)
          this.translate.use(d.language)
        },
        error: () => this.toast.error()
      })
    }
    this.editMode.set(false)
  }

  cancel() {
    const d = this.profile()
    if (d) {
      this.fg.setValue({
        email: d.email,
        phone: d.phone,
        mobile: d.mobile,
        firstName: d.firstName,
        lastName: d.lastName,
        dateOfBirth: d.dateOfBirth,
        gender: d.gender,
        profilePicture: d.profilePicture,
        website: d.website,
        language: d.language
      })
    }
    this.fg.markAsPristine()
    this.editMode.set(false)
  }
}
