import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, ElementRef, inject, model, signal, viewChild } from '@angular/core'
import { toObservable, toSignal } from '@angular/core/rxjs-interop'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'
import { StepperInputComponent } from '@open-event/ui'
import { debounceTime, distinctUntilChanged, map } from 'rxjs'
import { SEAT_COLORS, SEAT_ICONS } from '../site-layout/site-layout-seat'
import { getCanvasSize, getCapacity, getRows, getSize, GRID, LayoutDraftBlock, LayoutFloor, MAX_STAGE_SIZE, moveTo, placeBlocks, resizeTo, rotateTo } from '../site-layout/site-layout.model'

const ZOOM_STEP = 1.25
const ARROWS: Record<string, [number, number]> = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }

@Component({
  selector: 'admin-site-layout-floor',
  templateUrl: './site-layout-floor.component.html',
  imports: [MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, StepperInputComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteLayoutFloorComponent {
  private container = viewChild.required<ElementRef<HTMLElement>>('container')
  private width = signal(0)
  private pointer?: { id: number; x: number; y: number }

  readonly blocks = model.required<LayoutDraftBlock[]>()
  readonly floor = model.required<LayoutFloor>()

  readonly icons = SEAT_ICONS
  readonly colors = SEAT_COLORS
  readonly step = GRID
  readonly maxSize = MAX_STAGE_SIZE
  readonly hasStage = computed(() => this.blocks().some((b) => b.type === 'STAGE'))
  readonly selected = signal<number | undefined>(undefined)
  readonly drag = signal<{ key: number; x: number; y: number } | undefined>(undefined)
  readonly placed = computed(() => placeBlocks(this.blocks()))
  readonly entries = computed(() => this.placed().map((block) => ({ block, size: getSize(block), rows: getRows(block), capacity: getCapacity([block]) })))
  readonly current = computed(() => this.placed().find((b) => b.key === this.selected()))
  readonly canvas = computed(() => getCanvasSize(this.placed()))
  readonly fit = computed(() => Math.min(1, (this.width() || this.canvas().width) / this.canvas().width))
  readonly custom = signal<number | undefined>(undefined)
  readonly zoom = computed(() => this.custom() ?? this.fit())
  readonly percent = computed(() => Math.round(this.zoom() * 100))
  readonly image = toSignal(
    toObservable(this.floor).pipe(
      map((floor) => floor.floorUrl.trim()),
      distinctUntilChanged(),
      debounceTime(400)
    ),
    { initialValue: '' }
  )
  readonly imageFailed = signal(false)

  constructor() {
    const observer = new ResizeObserver(([entry]) => this.width.set(entry.contentRect.width))
    inject(DestroyRef).onDestroy(() => observer.disconnect())
    effect(() => {
      observer.disconnect()
      observer.observe(this.container().nativeElement)
    })
    effect(() => {
      this.image()
      this.imageFailed.set(false)
    })
  }

  changeZoom(direction: number) {
    this.custom.set(Math.min(2, Math.max(0.2, this.zoom() * ZOOM_STEP ** direction)))
  }

  start(event: PointerEvent, block: LayoutDraftBlock) {
    if (event.button !== 0 || this.pointer) return
    const target = event.currentTarget as HTMLElement
    target.setPointerCapture(event.pointerId)
    this.pointer = { id: event.pointerId, x: event.clientX, y: event.clientY }
    this.selected.set(block.key)
  }

  move(event: PointerEvent, key: number) {
    if (this.pointer?.id !== event.pointerId) return
    const x = (event.clientX - this.pointer.x) / this.zoom()
    const y = (event.clientY - this.pointer.y) / this.zoom()
    this.drag.set({ key, x, y })
  }

  end(event: PointerEvent, key: number) {
    if (this.pointer?.id !== event.pointerId) return
    const drag = this.drag()
    this.cancel()
    if (!drag || Math.hypot(drag.x, drag.y) < GRID / 2) return
    this.change(key, (block) => moveTo(block, (block.posX ?? 0) + drag.x, (block.posY ?? 0) + drag.y, GRID))
  }

  cancel() {
    this.pointer = undefined
    this.drag.set(undefined)
  }

  handleKey(event: KeyboardEvent, key: number) {
    const arrow = ARROWS[event.key]
    if (!arrow) return
    event.preventDefault()
    const step = event.shiftKey ? 1 : GRID
    this.change(key, (block) => moveTo(block, (block.posX ?? 0) + arrow[0] * step, (block.posY ?? 0) + arrow[1] * step))
  }

  rotate(key: number, angle: number) {
    this.change(key, (block) => rotateTo(block, block.rotation + angle))
  }

  setRotation(key: number, rotation: number) {
    this.change(key, (block) => rotateTo(block, rotation))
  }

  resize(key: number, size: { width?: number; height?: number }) {
    this.change(key, (block) => resizeTo(block, size))
  }

  changeFloor(change: Partial<LayoutFloor>) {
    this.floor.update((floor) => ({ ...floor, ...change }))
  }

  private change(key: number, update: (block: LayoutDraftBlock) => LayoutDraftBlock) {
    this.blocks.set(this.placed().map((block) => (block.key === key ? update(block) : block)))
  }
}
