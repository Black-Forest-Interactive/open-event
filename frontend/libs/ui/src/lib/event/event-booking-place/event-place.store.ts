import { HttpErrorResponse } from '@angular/common/http'
import { computed, inject, Injectable, InjectionToken, OnDestroy, signal } from '@angular/core'
import { TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventPlaceAPI, EventPlaceInfo, SeatHold, SeatHoldRequest, SeatHoldResult } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { getPlaceModes, getSeatName, PlaceMode, withoutHold } from '../seat-map/seat-map.model'

export const EVENT_PLACE_API = new InjectionToken<EventPlaceAPI>('EVENT_PLACE_API')

const HOLD_KEY = 'event.place.hold'

@Injectable()
export class EventPlaceStore implements OnDestroy {
  private service = inject(EVENT_PLACE_API)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  private eventId: string | undefined
  private hold: SeatHold | undefined
  private deadline = 0
  private dirty = false
  private outdated = false
  private paused = false
  private destroyed = false
  private timer = setInterval(() => this.tick(), 500)

  readonly info = signal<EventPlaceInfo | undefined>(undefined)
  readonly loading = signal(false)
  readonly failed = signal(false)
  readonly syncing = signal(false)
  readonly count = signal(1)
  readonly mode = signal<PlaceMode>('FREE')
  readonly selected = signal<number[]>([])
  readonly standingId = signal<number | undefined>(undefined)
  readonly secondsLeft = signal(0)
  private held = signal(0)

  readonly modes = computed(() => {
    const info = this.info()
    return info ? getPlaceModes(info) : []
  })
  readonly complete = computed(() => {
    if (this.failed() || this.loading()) return false
    if (!this.info() || this.count() === 0 || this.mode() === 'FREE') return true
    return !this.syncing() && this.held() === this.count()
  })
  readonly names = computed(() => {
    const info = this.info()
    if (!info) return []
    if (this.mode() === 'SEAT') return this.selected().map((id) => getSeatName(info, id))
    const block = info.plan.blocks.find((b) => b.id === this.standingId())
    return this.mode() === 'STANDING' && block ? Array.from({ length: this.count() }, () => block.name) : []
  })

  ngOnDestroy() {
    this.destroyed = true
    clearInterval(this.timer)
    if (!this.syncing()) this.release().then()
  }

  async load(eventId: string) {
    this.eventId = eventId
    this.loading.set(true)
    await this.releaseLeftover()
    await this.refresh()
    this.loading.set(false)
    const modes = this.modes()
    if (!modes.includes(this.mode()) || !this.hold) this.mode.set(modes[0] ?? 'FREE')
    this.sync().then()
  }

  getToken(): string | null {
    return this.hold?.token ?? null
  }

  setCount(count: number) {
    if (count === this.count()) return
    this.count.set(count)
    this.selected.update((ids) => ids.slice(0, count))
    this.sync().then()
  }

  setMode(mode: PlaceMode) {
    const standing = this.info()?.standing ?? []
    this.mode.set(mode)
    this.selected.set([])
    this.standingId.set(mode === 'STANDING' && standing.length === 1 && standing[0].free >= this.count() ? standing[0].blockId : undefined)
    this.sync().then()
  }

  setStanding(blockId: number) {
    this.standingId.set(blockId)
    this.sync().then()
  }

  toggle(seatId: number) {
    const ids = this.selected()
    this.selected.set(ids.includes(seatId) ? ids.filter((id) => id !== seatId) : [...ids, seatId].slice(-this.count()))
    this.sync().then()
  }

  pause() {
    this.paused = true
  }

  async resume() {
    this.paused = false
    await this.refresh()
    await this.sync()
  }

  consume() {
    this.setHold(undefined)
  }

  private async sync() {
    this.dirty = true
    if (this.syncing()) return
    this.syncing.set(true)
    while (this.dirty && !this.destroyed) {
      this.dirty = false
      await this.send()
    }
    this.syncing.set(false)
    if (this.destroyed) await this.release()
  }

  private async send() {
    const request = this.getRequest()
    if (!this.eventId || !this.info()) return
    if (!request) return this.release()
    try {
      this.apply(await toPromise(this.service.hold(this.eventId, request)))
    } catch {
      this.clearSelection()
      await this.release()
      await this.refresh()
      this.show('ticket.place.message.failed')
    }
    if (this.outdated) {
      this.outdated = false
      await this.refresh()
    }
  }

  private apply(result: SeatHoldResult) {
    if (result.unavailableSeatIds.length === 0 && result.unavailableBlockIds.length === 0) {
      this.setHold(result.hold ?? undefined)
      return
    }
    const info = this.info()
    const names = result.unavailableSeatIds.map((id) => (info ? getSeatName(info, id) : ''))
    this.selected.update((ids) => ids.filter((id) => !result.unavailableSeatIds.includes(id)))
    if (result.unavailableBlockIds.length > 0) this.standingId.set(undefined)
    this.dirty = true
    this.outdated = true
    if (names.length > 0) this.show(names.length === 1 ? 'ticket.place.message.seatTaken' : 'ticket.place.message.seatsTaken', { names: names.join(', ') })
    else this.show('ticket.place.message.standingFull')
  }

  private getRequest(): SeatHoldRequest | undefined {
    const token = this.getToken()
    const blockId = this.standingId()
    if (this.count() === 0) return undefined
    if (this.mode() === 'SEAT' && this.selected().length > 0) return { token, seatIds: this.selected(), standing: [] }
    if (this.mode() === 'STANDING' && blockId !== undefined) return { token, seatIds: [], standing: [{ blockId, amount: this.count() }] }
    return undefined
  }

  private async release() {
    const token = this.getToken()
    this.setHold(undefined)
    if (!token || !this.eventId) return
    await toPromise(this.service.release(this.eventId, token)).catch(() => undefined)
  }

  private async releaseLeftover() {
    const [eventId, token] = sessionStorage.getItem(HOLD_KEY)?.split(':') ?? []
    if (!token || token === this.getToken()) return
    sessionStorage.removeItem(HOLD_KEY)
    await toPromise(this.service.release(eventId, token)).catch(() => undefined)
  }

  private async refresh() {
    if (!this.eventId) return
    try {
      const info = await toPromise(this.service.getInfo(this.eventId))
      this.info.set(info ? withoutHold(info, this.hold) : undefined)
      this.failed.set(false)
    } catch (error) {
      const missing = error instanceof HttpErrorResponse && error.status === 404
      if (missing) this.info.set(undefined)
      this.failed.set(!missing)
    }
  }

  private setHold(hold: SeatHold | undefined) {
    this.hold = hold
    if (hold) sessionStorage.setItem(HOLD_KEY, `${this.eventId}:${hold.token}`)
    else sessionStorage.removeItem(HOLD_KEY)
    this.held.set(hold?.places.length ?? 0)
    this.deadline = hold ? Date.now() + hold.secondsLeft * 1000 : 0
    this.secondsLeft.set(hold?.secondsLeft ?? 0)
  }

  private tick() {
    if (!this.hold || this.paused) return
    const secondsLeft = Math.max(0, Math.ceil((this.deadline - Date.now()) / 1000))
    this.secondsLeft.set(secondsLeft)
    if (secondsLeft > 0 || this.syncing()) return
    this.setHold(undefined)
    this.clearSelection()
    this.refresh().then()
    this.show('ticket.place.message.expired')
  }

  private clearSelection() {
    this.selected.set([])
    this.standingId.set(undefined)
  }

  private show(key: string, params: Record<string, string> = {}) {
    this.translate.get(key, params).subscribe((msg) => this.toast.error(msg))
  }
}
