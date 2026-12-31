import { Component, inject, signal, ChangeDetectionStrategy } from '@angular/core'
import { FormsModule } from '@angular/forms'
import { MAT_DIALOG_DATA, MatDialogClose, MatDialogRef, MatDialogTitle } from '@angular/material/dialog'
import { TranslatePipe } from '@ngx-translate/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatFormField, MatHint, MatLabel } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { ParticipantCancelRequest } from '@open-event/core'
import { EventStripComponent } from '@open-event/ui'
import { EventDialogData } from '../../event/event-dialog-data'

export interface RegistrationCancelDialogData {
  /** show the optional message to the organizer (self cancel only) */
  withMessage: boolean
  event?: EventDialogData
  participant?: { name: string; size: number }
}

@Component({
  selector: 'portal-registration-cancel-dialog',
  templateUrl: './registration-cancel-dialog.component.html',
  styleUrls: ['./registration-cancel-dialog.component.scss'],
  imports: [MatDialogTitle, TranslatePipe, MatButton, MatIconButton, MatIcon, MatDialogClose, MatFormField, MatLabel, MatHint, MatInput, MatSlideToggle, FormsModule, EventStripComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RegistrationCancelDialogComponent {
  dialogRef = inject<MatDialogRef<RegistrationCancelDialogComponent>>(MatDialogRef)
  private data = inject<RegistrationCancelDialogData | undefined>(MAT_DIALOG_DATA, { optional: true })

  readonly maxLength = 1000
  readonly withMessage = this.data?.withMessage === true
  readonly event = this.data?.event
  readonly participant = this.data?.participant
  readonly message = signal('')
  readonly notify = signal(true)

  submit() {
    this.dialogRef.close(new ParticipantCancelRequest(this.message().trim().slice(0, this.maxLength), this.withMessage || this.notify()))
  }
}
