import { computed, inject, Injectable, linkedSignal, resource, signal } from '@angular/core'
import { TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SeatReservation, SeatReservationChangeRequest, TicketContact } from '@open-event/core'
import { SeatReservationService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'
import { getSeatName } from '@open-event/ui'
import { catchError, forkJoin, map, Observable, of } from 'rxjs'
import { PortalEventPlaceAPI } from '../event-booking/event-place.api'
import { assignColors, getOwner, getSummary, setStanding, toggleRow, toggleSeat, toPlaceRequest, withoutReservations } from './event-reservation.util'

const DEFAULT_AMOUNT = 4

@Injectable()
export class EventReservationStore {
  private placeAPI = inject(PortalEventPlaceAPI)
  private service = inject(SeatReservationService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  readonly eventId = signal<number | undefined>(undefined)
  private dataResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.load(p.params), p.abortSignal)
  })
  private queue = new Map<string, () => Observable<unknown>>()

  readonly saving = signal(false)
  readonly loading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error())
  readonly loaded = computed(() => this.dataResource.hasValue())
  readonly info = computed(() => (this.dataResource.hasValue() ? this.dataResource.value().info : null))
  readonly reservations = linkedSignal<SeatReservation[] | undefined, SeatReservation[]>({
    source: () => (this.dataResource.hasValue() ? this.dataResource.value().reservations : undefined),
    computation: (value, previous) => value ?? previous?.value ?? []
  })
  readonly activeId = linkedSignal<number[], number | undefined>({
    source: () => this.reservations().map((r) => r.id),
    computation: (ids, previous) => (previous?.value && ids.includes(previous.value) ? previous.value : ids[0])
  })
  private colors = linkedSignal<SeatReservation[], Map<number, number>>({
    source: this.reservations,
    computation: (reservations, previous) => assignColors(reservations, previous?.value ?? new Map())
  })
  readonly owners = computed(() => new Map(this.reservations().map((r) => [r.id, getOwner(r, this.colors().get(r.id) ?? 0, r.id === this.activeId())])))
  readonly seatOwners = computed(() => {
    const owners = this.owners()
    return new Map(
      this.reservations().flatMap((r) =>
        r.places.flatMap((p) => {
          const owner = owners.get(r.id)
          return p.seatId === null || !owner ? [] : [[p.seatId, owner] as const]
        })
      )
    )
  })
  readonly summary = computed(() => {
    const info = this.info()
    return info ? getSummary(info, this.reservations()) : undefined
  })
  private blockIds = computed(() => new Map(this.info()?.plan.blocks.flatMap((b) => b.seats.map((s) => [s.id, b.id] as const))))

  reload() {
    this.dataResource.reload()
  }

  toggle(seatId: number) {
    const id = this.activeId()
    if (!id) return this.showError('ticket.reservation.message.noGroup')
    this.reservations.update((r) => toggleSeat(r, id, this.getPlace(seatId)))
    this.savePlaces(id)
  }

  toggleRow(seatIds: number[]) {
    const id = this.activeId()
    if (!id) return this.showError('ticket.reservation.message.noGroup')
    this.reservations.update((r) =>
      toggleRow(
        r,
        id,
        seatIds.map((s) => this.getPlace(s))
      )
    )
    this.savePlaces(id)
  }

  setStanding(blockId: number, amount: number) {
    const id = this.activeId()
    if (!id) return
    this.reservations.update((r) => setStanding(r, id, blockId, amount))
    this.savePlaces(id)
  }

  clear(id: number) {
    this.reservations.update((r) => r.map((x) => (x.id === id ? { ...x, places: [] } : x)))
    this.savePlaces(id)
  }

  setAmount(id: number, amount: number) {
    this.reservations.update((r) => r.map((x) => (x.id === id ? { ...x, amount } : x)))
    this.enqueue(`amount-${id}`, (eventId) => {
      const reservation = this.find(id)
      return reservation ? this.service.updateReservation(eventId, id, new SeatReservationChangeRequest(reservation.name, reservation.amount)) : of(null)
    })
  }

  create(name: string) {
    this.enqueue('create', (eventId) =>
      this.service.createReservation(eventId, new SeatReservationChangeRequest(name, DEFAULT_AMOUNT)).pipe(
        map((created) => {
          this.reservations.update((r) => [...r, created])
          this.activeId.set(created.id)
        })
      )
    )
  }

  fill(id: number) {
    this.activeId.set(id)
    this.enqueue(`fill-${id}`, (eventId) =>
      this.service.fill(eventId, id).pipe(
        map((filled) => {
          this.reservations.update((r) => r.map((x) => (x.id === id ? { ...x, places: filled.places } : x)))
          if (filled.places.length < filled.amount) this.showError('ticket.reservation.message.incomplete')
        })
      )
    )
  }

  remove(id: number) {
    this.enqueue(`delete-${id}`, (eventId) => this.service.deleteReservation(eventId, id).pipe(map(() => this.reservations.update((r) => r.filter((x) => x.id !== id)))))
  }

  issue(id: number, contact: TicketContact, done: () => void) {
    this.enqueue(
      `issue-${id}`,
      (eventId) =>
        this.service.issueTickets(eventId, id, contact).pipe(
          map(() => {
            this.translate.get('ticket.reservation.message.issued').subscribe((msg) => this.toast.success(msg))
            done()
            this.reload()
          })
        ),
      'ticket.reservation.message.issueFailed'
    )
  }

  private load(eventId: number) {
    return forkJoin([this.placeAPI.getInfo(eventId.toString()), this.service.getReservations(eventId)]).pipe(
      map(([info, reservations]) => ({ info: info ? withoutReservations(info, reservations) : null, reservations })),
      catchError((error) => {
        if (error.status === 404) return of({ info: null, reservations: [] })
        throw error
      })
    )
  }

  private savePlaces(id: number) {
    this.enqueue(`place-${id}`, (eventId) => {
      const reservation = this.find(id)
      if (!reservation) return of(null)
      return this.service.setPlaces(eventId, id, toPlaceRequest(reservation)).pipe(
        map((result) => {
          const info = this.info()
          if (result.unavailableSeatIds.length === 0 && result.unavailableBlockIds.length === 0) return
          const names = info ? result.unavailableSeatIds.map((s) => getSeatName(info, s)).join(', ') : ''
          this.showError(names ? 'ticket.reservation.message.taken' : 'ticket.place.message.standingFull', { names })
          this.queue.clear()
          this.reload()
        })
      )
    })
  }

  private enqueue(key: string, request: (eventId: number) => Observable<unknown>, errorKey = 'ticket.reservation.message.failed') {
    const eventId = this.eventId()
    if (!eventId) return
    this.queue.set(key, () =>
      request(eventId).pipe(
        catchError(() => {
          this.showError(errorKey)
          this.queue.clear()
          this.reload()
          return of(null)
        })
      )
    )
    if (!this.saving()) this.next()
  }

  private next() {
    const [entry] = this.queue
    this.saving.set(!!entry)
    if (!entry) return
    this.queue.delete(entry[0])
    entry[1]().subscribe({ complete: () => this.next() })
  }

  private find(id: number): SeatReservation | undefined {
    return this.reservations().find((r) => r.id === id)
  }

  private getPlace(seatId: number) {
    return { blockId: this.blockIds().get(seatId) ?? 0, seatId }
  }

  private showError(key: string, params: Record<string, string> = {}) {
    this.translate.get(key, params).subscribe((msg) => this.toast.error(msg))
  }
}
