import { HttpErrorResponse } from '@angular/common/http'
import { ChangeDetectionStrategy, Component, computed, inject, resource } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { VisitService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { catchError, map, of, throwError } from 'rxjs'

@Component({
  selector: 'portal-visit',
  templateUrl: './visit.component.html',
  imports: [RouterLink, MatButton, MatIcon, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class VisitComponent {
  private service = inject(VisitService)
  private token = toSignal(inject(ActivatedRoute).paramMap.pipe(map((p) => p.get('token') ?? undefined)))
  private visitResource = resource({
    params: this.token,
    loader: (p) => toPromise(this.service.visit(p.params).pipe(catchError((error) => (error instanceof HttpErrorResponse && error.status === 404 ? of(null) : throwError(() => error)))), p.abortSignal)
  })

  readonly loading = this.visitResource.isLoading
  readonly failed = computed(() => !!this.visitResource.error())
  readonly info = computed(() => (this.visitResource.hasValue() ? this.visitResource.value() : null))

  reload() {
    this.visitResource.reload()
  }
}
