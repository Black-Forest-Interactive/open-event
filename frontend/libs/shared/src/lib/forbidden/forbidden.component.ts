import { Component, inject, ChangeDetectionStrategy } from '@angular/core'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'

@Component({
  selector: 'lib-forbidden',
  imports: [RouterLink, MatButton, MatIcon, TranslatePipe],
  templateUrl: './forbidden.component.html',
  styleUrls: ['./forbidden.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ForbiddenComponent {
  readonly feedbackLink: string | undefined = inject(ActivatedRoute).snapshot.data['feedbackLink']
}
