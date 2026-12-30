import { ChangeDetectionStrategy, Component, inject, input, OnInit, output, signal } from '@angular/core'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe } from '@ngx-translate/core'
import { ProgramItemChangeRequest, WorshipItemInfo, WorshipPersonInfo } from '@open-event/portal'
import { toTime } from '../program.util'

const MAX_MINUTES = 600

@Component({
  selector: 'portal-program-item-form',
  templateUrl: './program-item-form.component.html',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatInput, MatSelectModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ProgramItemFormComponent implements OnInit {
  item = input<WorshipItemInfo>()
  people = input<WorshipPersonInfo[]>([])
  saving = input(false)
  saved = output<ProgramItemChangeRequest>()
  canceled = output<void>()
  removed = output<void>()

  readonly preparation = signal(false)
  readonly fg = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    key: ['', Validators.maxLength(255)],
    start: [''],
    minutes: new FormControl<number | null>(null, [Validators.min(0), Validators.max(MAX_MINUTES), Validators.pattern(/^\d+$/)]),
    personId: new FormControl<number | null>(null),
    who: ['', Validators.maxLength(255)],
    note: ['', Validators.maxLength(255)],
    technique: ['', Validators.maxLength(255)]
  })

  ngOnInit() {
    const item = this.item()
    if (!item) return
    const { title, key, time, preparation, minutes, personId, ownWho, note, technique } = item
    this.fg.setValue({ title, key: key ?? '', start: preparation ? toTime(time) : '', minutes, personId, who: ownWho, note, technique })
    this.setPreparation(preparation)
  }

  setPreparation(value: boolean) {
    this.preparation.set(value)
    const { start } = this.fg.controls
    start.setValidators(value ? Validators.required : null)
    start.updateValueAndValidity()
  }

  save() {
    if (this.saving()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const { title, key, start, minutes, personId, who, note, technique } = this.fg.getRawValue()
    const song = this.item()?.song
    const ownKey = song && key.trim() !== song.key ? key.trim() || null : null
    this.saved.emit({
      songId: song?.id ?? null,
      title: song ? '' : title.trim(),
      key: ownKey,
      start: this.preparation() ? start : null,
      minutes: this.preparation() ? null : minutes,
      personId,
      who: who.trim(),
      note: note.trim(),
      technique: technique.trim()
    })
  }
}
