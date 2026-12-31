import { Component, inject, OnInit, ChangeDetectionStrategy } from '@angular/core'

import { Router, RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatCard } from '@angular/material/card'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { AccountSearchEntry, AccountSearchRequest, AccountSearchResponse } from '@open-event/core'
import { AccountService } from '@open-event/admin'
import { HotToastService } from '@ngxpert/hot-toast'
import { MatDialog } from '@angular/material/dialog'
import { PageEvent } from '@angular/material/paginator'
import { AccountChangeDialogComponent } from './account-change-dialog/account-change-dialog.component'
import { AccountTableComponent } from './account-table/account-table.component'
import { BoardComponent, BoardToolbarActions } from '../../shared/board/board.component'
import { ConfirmService } from '../../shared/confirm.service'

@Component({
  selector: 'admin-account',
  imports: [RouterLink, MatButton, MatCard, MatIcon, TranslatePipe, AccountTableComponent, BoardComponent, BoardToolbarActions],
  templateUrl: './account.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './account.component.scss'
})
export class AccountComponent implements OnInit {
  reloading: boolean = false
  pageSize: number = 25
  pageNumber: number = 0
  totalElements: number = 0
  data: AccountSearchEntry[] = []
  request = new AccountSearchRequest('')
  private service = inject(AccountService)
  private toast = inject(HotToastService)
  private dialog = inject(MatDialog)
  private confirm = inject(ConfirmService)
  private router = inject(Router)

  get fullTextSearch(): string {
    return this.request.fullTextSearch
  }

  set fullTextSearch(val: string) {
    if (this.request.fullTextSearch === val) return
    this.request.fullTextSearch = val
    this.search()
  }

  ngOnInit() {
    this.search()
  }

  search() {
    this.load(0, this.pageSize)
  }

  reload() {
    this.load(0, this.pageSize)
  }

  handlePageChange(event: PageEvent) {
    if (this.reloading) return
    this.pageSize = event.pageSize
    this.load(event.pageIndex, event.pageSize)
  }

  create() {
    const dialogRef = this.dialog.open(AccountChangeDialogComponent, {
      width: '400px',
      data: null
    })
    dialogRef.afterClosed().subscribe((account) => {
      if (account) this.search()
    })
  }

  edit(entry: AccountSearchEntry) {
    const dialogRef = this.dialog.open(AccountChangeDialogComponent, {
      width: '400px',
      data: entry
    })
    dialogRef.afterClosed().subscribe((account) => {
      if (account) this.search()
    })
  }

  delete(entry: AccountSearchEntry) {
    const details = [`${entry.firstName} ${entry.lastName}`, entry.email].filter((value) => value.trim())
    this.confirm
      .run({ title: 'account.dialog.delete.title', text: 'account.dialog.delete.question', details }, () => this.service.deleteAccount(entry.id), 'account.dialog.delete.failed')
      .subscribe(() => this.search())
  }

  createEvent(entry: AccountSearchEntry) {
    this.router.navigate(['/account', entry.id, 'event'])
  }

  private load(page: number, size: number) {
    if (this.reloading) return
    this.reloading = true
    this.service.search(this.request, page, size).subscribe({
      next: (value) => this.handleData(value),
      error: (e) => this.handleError(e)
    })
  }

  private handleData(response: AccountSearchResponse) {
    const p = response.result
    this.data = p.content
    this.pageSize = p.pageable.size
    this.pageNumber = p.pageable.number
    this.totalElements = p.totalSize
    this.reloading = false
  }

  private handleError(err: any) {
    if (err) this.toast.error()
    this.reloading = false
  }
}
