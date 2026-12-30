import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { DatePipe, NgTemplateOutlet } from '@angular/common'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { PublicProgram, PublicProgramItem } from '@open-event/external'

@Component({
  selector: 'app-appointment-program',
  templateUrl: './appointment-program.component.html',
  imports: [DatePipe, NgTemplateOutlet, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AppointmentProgramComponent {
  readonly program = input.required<PublicProgram>()

  readonly preparation = computed(() => this.program().items.filter((i) => i.preparation))
  readonly items = computed(() => this.program().items.filter((i) => !i.preparation))

  toTime(value: string): string {
    return value.slice(0, 5)
  }

  getDetails(item: PublicProgramItem): string {
    return [item.author, item.meter, item.tempo ? `${item.tempo} BPM` : null].filter((v) => v).join(' · ')
  }
}
