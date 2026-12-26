import { ChangeDetectionStrategy, Component, inject } from '@angular/core'
import { MAT_DIALOG_DATA, MatDialogClose, MatDialogTitle } from '@angular/material/dialog'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { EventStripComponent } from '@open-event/ui'
import { EventDialogData } from '../event-dialog-data'

@Component({
  selector: 'portal-event-delete-dialog',
  templateUrl: './event-delete-dialog.component.html',
  styleUrls: ['./event-delete-dialog.component.scss'],
  imports: [MatDialogTitle, MatDialogClose, MatButton, MatIconButton, MatIcon, TranslatePipe, EventStripComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventDeleteDialogComponent {
  readonly data = inject<EventDialogData>(MAT_DIALOG_DATA)
}
