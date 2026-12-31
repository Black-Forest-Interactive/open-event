import { ChangeDetectionStrategy, Component, computed, inject, resource } from '@angular/core'
import { Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { MatTabsModule } from '@angular/material/tabs'
import { ActivatedRoute } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { AccountService } from '@open-event/admin'
import { toPromise } from '@open-event/shared'
import { map } from 'rxjs'
import { BoardComponent } from '../../../shared/board/board.component'
import { AccountDetailsAddressComponent } from '../account-details-address/account-details-address.component'
import { AccountDetailsEventsComponent } from '../account-details-events/account-details-events.component'
import { AccountDetailsIdpComponent } from '../account-details-idp/account-details-idp.component'
import { AccountDetailsPersonComponent } from '../account-details-person/account-details-person.component'

@Component({
  selector: 'admin-account-details',
  templateUrl: './account-details.component.html',
  imports: [MatTabsModule, TranslatePipe, BoardComponent, AccountDetailsAddressComponent, AccountDetailsEventsComponent, AccountDetailsIdpComponent, AccountDetailsPersonComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDetailsComponent {
  private service = inject(AccountService)
  private location = inject(Location)
  private id = toSignal(inject(ActivatedRoute).paramMap.pipe(map((params) => Number(params.get('id')))))

  private accountResource = resource({
    params: () => this.id() || undefined,
    loader: ({ params, abortSignal }) => toPromise(this.service.getAccount(params), abortSignal)
  })

  readonly account = computed(() => (this.accountResource.hasValue() ? this.accountResource.value() : undefined))
  readonly loading = this.accountResource.isLoading
  readonly failed = computed(() => !!this.accountResource.error())

  back() {
    this.location.back()
  }

  reload() {
    this.accountResource.reload()
  }
}
