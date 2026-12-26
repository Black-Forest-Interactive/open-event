import { Component, inject, ChangeDetectionStrategy } from '@angular/core'
import { MAT_DIALOG_DATA, MatDialogClose, MatDialogTitle } from '@angular/material/dialog'
import { Address } from '@open-event/core'
import { TranslatePipe } from '@ngx-translate/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'

@Component({
  selector: 'portal-address-delete-dialog',
  templateUrl: './address-delete-dialog.component.html',
  styleUrl: './address-delete-dialog.component.scss',
  imports: [MatDialogTitle, TranslatePipe, MatDialogClose, MatButton, MatIconButton, MatIcon],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AddressDeleteDialogComponent {
  data = inject<Address>(MAT_DIALOG_DATA)
}
