import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import qrcode from 'qrcode-generator'

const QUIET_ZONE = 4

@Component({
  selector: 'lib-qr-code',
  templateUrl: './qr-code.component.html',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class QrCodeComponent {
  value = input.required<string>()
  label = input.required<string>()

  private code = computed(() => {
    const code = qrcode(0, 'M')
    code.addData(this.value())
    code.make()
    return code
  })

  readonly size = computed(() => this.code().getModuleCount() + 2 * QUIET_ZONE)
  readonly path = computed(() => {
    const code = this.code()
    const modules = Array.from({ length: code.getModuleCount() }, (_, i) => i)
    return modules.flatMap((row) => modules.filter((col) => code.isDark(row, col)).map((col) => `M${col + QUIET_ZONE} ${row + QUIET_ZONE}h1v1h-1z`)).join('')
  })
}
