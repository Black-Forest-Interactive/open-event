import { Component, inject, signal, ChangeDetectionStrategy } from '@angular/core'
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogClose, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog'
import { AccountChangeRequest, AccountInfo, AccountSearchEntry, AccountSetupRequest, ProfileChangeRequest } from '@open-event/core'

import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { forkJoin, Observable, switchMap } from 'rxjs'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatButton } from '@angular/material/button'
import { AccountService } from '@open-event/admin'

@Component({
  selector: 'admin-account-change-dialog',
  imports: [TranslatePipe, ReactiveFormsModule, MatFormField, MatDialogActions, MatIcon, MatInput, MatLabel, MatDialogClose, MatButton, MatDialogTitle, MatDialogContent],
  templateUrl: './account-change-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './account-change-dialog.component.scss'
})
export class AccountChangeDialogComponent {
  dialogRef = inject<MatDialogRef<AccountChangeDialogComponent>>(MatDialogRef)
  data = inject<AccountSearchEntry | undefined>(MAT_DIALOG_DATA)
  fg: FormGroup
  readonly processing = signal(false)
  private service = inject(AccountService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  constructor() {
    const data = this.data
    const fb = inject(FormBuilder)

    this.fg = fb.group({
      firstName: [data?.firstName ?? '', Validators.required],
      lastName: [data?.lastName ?? '', Validators.required],
      email: [data?.email ?? '', Validators.compose([Validators.email])],
      phone: [data?.phone ?? ''],
      mobile: [data?.mobile ?? '']
    })
  }

  submit() {
    if (!this.fg.valid || this.processing()) return
    const value = this.fg.value
    const name = value.firstName + ' ' + value.lastName
    const saved$ = this.data
      ? this.update(+this.data.id, name)
      : this.service.setupAccount(
          new AccountSetupRequest(
            new AccountChangeRequest(name, '', undefined),
            new ProfileChangeRequest(value.email, value.phone, value.mobile, value.firstName, value.lastName, undefined, undefined, undefined, undefined, '')
          )
        )
    this.processing.set(true)
    saved$.subscribe({
      next: (a) => this.dialogRef.close(a),
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('account.review.message.failed'))
      }
    })
  }

  private update(id: number, name: string): Observable<AccountInfo> {
    const value = this.fg.value
    return forkJoin([this.service.getAccount(id), this.service.getProfile(id)]).pipe(
      switchMap(([account, profile]) =>
        this.service.updateSetupAccount(
          id,
          new AccountSetupRequest(
            new AccountChangeRequest(account.externalId ? account.name : name, account.iconUrl, undefined),
            new ProfileChangeRequest(
              value.email,
              value.phone,
              value.mobile,
              value.firstName,
              value.lastName,
              profile.dateOfBirth,
              profile.gender,
              profile.profilePicture,
              profile.website,
              profile.language
            )
          )
        )
      )
    )
  }
}
