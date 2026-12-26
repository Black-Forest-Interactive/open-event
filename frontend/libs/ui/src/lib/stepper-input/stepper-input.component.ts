import { Component, input, output, ChangeDetectionStrategy } from '@angular/core'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'

@Component({
  selector: 'lib-stepper-input',
  imports: [MatIconButton, MatIcon],
  templateUrl: './stepper-input.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './stepper-input.component.scss'
})
export class StepperInputComponent {
  value = input.required<number>()
  min = input<number>(1)
  max = input<number | undefined>(undefined)
  step = input<number>(1)
  /** accessible names (translated by the caller) for the value field and the -/+ buttons */
  label = input<string>('')
  decrementLabel = input<string>('-')
  incrementLabel = input<string>('+')

  changed = output<number>()

  decrement() {
    this.changed.emit(this.limit(this.value() - this.step()))
  }

  increment() {
    this.changed.emit(this.limit(this.value() + this.step()))
  }

  setValue(raw: string) {
    const parsed = Math.round(Number(raw))
    if (isNaN(parsed)) return
    this.changed.emit(this.limit(parsed))
  }

  private limit(value: number) {
    return Math.max(this.min(), Math.min(this.max() ?? value, value))
  }
}
