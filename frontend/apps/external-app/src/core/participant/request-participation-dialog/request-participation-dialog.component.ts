import { Component, inject, ChangeDetectionStrategy } from '@angular/core'
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog'
import { ExternalParticipantAddRequest } from '@open-event/external'
import { MatInputModule } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'
import { MatButtonModule } from '@angular/material/button'
import { MatIconModule } from '@angular/material/icon'

@Component({
  selector: 'app-request-participation-dialog',
  imports: [MatDialogModule, MatInputModule, MatButtonModule, MatIconModule, ReactiveFormsModule, TranslatePipe],
  templateUrl: './request-participation-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './request-participation-dialog.component.scss'
})
export class RequestParticipationDialogComponent {
  dialogRef = inject(MatDialogRef<RequestParticipationDialogComponent>)
  private fb = inject(FormBuilder)
  readonly limit = inject<{ limit: number | null }>(MAT_DIALOG_DATA).limit

  fg: FormGroup = this.fb.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: ['', Validators.compose([Validators.required, Validators.email])],
    phone: [''],
    mobile: [''],
    size: [1, Validators.compose([Validators.required, Validators.min(1), ...(this.limit ? [Validators.max(this.limit)] : [])])]
  })

  submit() {
    if (!this.fg.valid) return
    const value = this.fg.value
    this.dialogRef.close(new ExternalParticipantAddRequest(value.firstName, value.lastName, value.email, value.phone, value.mobile, value.size))
  }
}
