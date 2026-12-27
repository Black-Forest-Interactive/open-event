import { inject, Pipe, PipeTransform } from '@angular/core'
import { TranslateService } from '@ngx-translate/core'

@Pipe({ name: 'navLabel', pure: false })
export class NavLabelPipe implements PipeTransform {
  private translate = inject(TranslateService)

  transform(text: string): string {
    const label: unknown = text ? this.translate.instant(text) : text
    return typeof label === 'string' ? label : text
  }
}
