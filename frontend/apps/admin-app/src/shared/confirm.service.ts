import { inject, Injectable } from '@angular/core'
import { MatDialog } from '@angular/material/dialog'
import { TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { ConfirmDialogComponent, ConfirmDialogConfig } from '@open-event/shared'
import { catchError, EMPTY, filter, Observable, switchMap } from 'rxjs'

@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  run<T>(config: ConfirmDialogConfig, action: () => Observable<T>, failed = 'action.failed'): Observable<T> {
    return this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: config })
      .afterClosed()
      .pipe(
        filter((confirmed) => !!confirmed),
        switchMap(() => action()),
        catchError(() => {
          this.toast.error(this.translate.instant(failed))
          return EMPTY
        })
      )
  }
}
