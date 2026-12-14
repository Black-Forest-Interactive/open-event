import { Component, ChangeDetectionStrategy } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'

@Component({
  selector: 'lib-page-not-found',
  imports: [RouterLink, MatButton, MatIcon, TranslatePipe],
  templateUrl: './page-not-found.component.html',
  styleUrls: ['./page-not-found.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class PageNotFoundComponent {}
