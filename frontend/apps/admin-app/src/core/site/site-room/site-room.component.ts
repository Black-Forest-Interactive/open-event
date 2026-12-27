import { ChangeDetectionStrategy, Component, inject, input, OnInit, output, signal } from '@angular/core'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { Room, ROOM_STATUS, ROOM_TYPES, RoomChangeRequest, RoomStatus, RoomType } from '@open-event/core'
import { getErrorKey } from '../site-error'
import { SiteRoomGroupComponent } from '../site-room-group/site-room-group.component'
import { SiteVenueComponent } from '../site-venue/site-venue.component'

@Component({
  selector: 'admin-site-room',
  templateUrl: './site-room.component.html',
  imports: [ReactiveFormsModule, MatButton, MatCheckbox, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, TranslatePipe, SiteRoomGroupComponent, SiteVenueComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteRoomComponent implements OnInit {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable

  readonly siteId = input.required<number>()
  readonly room = input<Room>()

  readonly changed = output<void>()
  readonly closed = output<void>()

  readonly types = ROOM_TYPES
  readonly statuses = ROOM_STATUS
  readonly fg = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    label: ['', Validators.maxLength(255)],
    floor: new FormControl<number | null>(null, [Validators.min(-99), Validators.max(999), Validators.pattern(/^-?\d+$/)]),
    capacity: new FormControl<number | null>(null, [Validators.min(0), Validators.max(1000000), Validators.pattern(/^\d+$/)]),
    type: ['MEETING' as RoomType],
    status: ['ACTIVE' as RoomStatus],
    confirmationRequired: [true]
  })
  readonly confirming = signal(false)
  readonly processing = signal(false)

  ngOnInit() {
    const room = this.room()
    if (room) this.fg.reset({ name: room.name, label: room.label, floor: room.floor, capacity: room.capacity, type: room.type, status: room.status, confirmationRequired: room.confirmationRequired })
  }

  save() {
    if (this.processing()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    const request = new RoomChangeRequest(value.name.trim(), value.label.trim(), value.floor, value.capacity, value.type, value.status, value.confirmationRequired)
    const id = this.room()?.id
    this.processing.set(true)
    const saved$ = id ? this.service.updateRoom(this.siteId(), id, request) : this.service.createRoom(this.siteId(), request)
    saved$.subscribe({
      next: () => this.finish('site.room.message.saved'),
      error: (error) => this.fail(getErrorKey(error, 'site.room.message.saveFailed'))
    })
  }

  delete(room: Room) {
    if (this.processing()) return
    this.processing.set(true)
    this.service.deleteRoom(this.siteId(), room.id).subscribe({
      next: () => this.finish('site.room.message.deleted'),
      error: (error) => this.fail(getErrorKey(error, 'site.room.message.deleteFailed'))
    })
  }

  private finish(key: string) {
    this.processing.set(false)
    this.toast.success(this.translate.instant(key))
    this.changed.emit()
  }

  private fail(key: string) {
    this.processing.set(false)
    this.toast.error(this.translate.instant(key))
  }
}
