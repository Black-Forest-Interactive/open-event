import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core'
import { CdkTrapFocus } from '@angular/cdk/a11y'
import { CdkConnectedOverlay, ConnectedPosition } from '@angular/cdk/overlay'

@Component({
  selector: 'lib-popover',
  imports: [CdkConnectedOverlay, CdkTrapFocus],
  templateUrl: './popover.component.html',
  styleUrl: './popover.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class PopoverComponent {
  label = input.required<string>()
  align = input<'start' | 'end'>('start')

  readonly origin = signal<HTMLElement | undefined>(undefined)
  readonly positions = computed<ConnectedPosition[]>(() => {
    const align = this.align()
    return [
      { originX: align, originY: 'bottom', overlayX: align, overlayY: 'top' },
      { originX: align, originY: 'top', overlayX: align, overlayY: 'bottom' }
    ]
  })

  open(origin: HTMLElement) {
    this.origin.set(origin)
  }

  close() {
    this.origin.set(undefined)
  }
}
