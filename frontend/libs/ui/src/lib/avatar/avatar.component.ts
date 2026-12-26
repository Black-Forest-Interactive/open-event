import { Component, computed, input, ChangeDetectionStrategy } from '@angular/core'

@Component({
  selector: 'lib-avatar',
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './avatar.component.html'
})
export class AvatarComponent {
  name = input.required<string>()
  size = input<'sm' | 'md' | 'lg' | 'xl'>('md')

  readonly initials = computed(() => {
    const parts = this.name().trim().split(/\s+/).filter((p) => p.length > 0)
    if (parts.length === 0) return ''
    if (parts.length === 1) return parts[0].charAt(0).toUpperCase()
    return (parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase()
  })
}
