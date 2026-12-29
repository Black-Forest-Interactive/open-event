import { ChangeDetectionStrategy, Component, DestroyRef, ElementRef, inject, input, NgZone, OnInit, output, signal, viewChild } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'

const SCAN_INTERVAL = 150
const MAX_SCAN_SIZE = 640

type ScannerState = 'STARTING' | 'RUNNING' | 'DENIED' | 'UNAVAILABLE'
type Decoder = (data: Uint8ClampedArray, width: number, height: number) => string | undefined

@Component({
  selector: 'lib-qr-scanner',
  templateUrl: './qr-scanner.component.html',
  styleUrl: './qr-scanner.component.scss',
  imports: [MatButton, MatIconButton, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class QrScannerComponent implements OnInit {
  paused = input(false)
  tone = input<'ok' | 'again' | 'no' | 'unknown'>('ok')
  scanned = output<string>()

  readonly state = signal<ScannerState>('STARTING')
  readonly torchAvailable = signal(false)
  readonly torch = signal(false)

  private zone = inject(NgZone)
  private video = viewChild.required<ElementRef<HTMLVideoElement>>('video')
  private canvas = document.createElement('canvas')
  private stream: MediaStream | undefined
  private timer: ReturnType<typeof setTimeout> | undefined
  private decode: Decoder | undefined
  private lastCode: string | undefined
  private destroyed = false

  constructor() {
    inject(DestroyRef).onDestroy(() => {
      this.destroyed = true
      this.stop()
    })
  }

  ngOnInit() {
    this.start().then()
  }

  async start() {
    this.stop()
    this.state.set('STARTING')
    if (!navigator.mediaDevices?.getUserMedia) return this.state.set('UNAVAILABLE')
    try {
      this.decode ??= await this.loadDecoder()
      const stream = await navigator.mediaDevices.getUserMedia({ audio: false, video: { facingMode: 'environment', width: { ideal: 1280 }, height: { ideal: 720 } } })
      if (this.destroyed) return stream.getTracks().forEach((t) => t.stop())
      this.stream = stream
      const video = this.video().nativeElement
      video.srcObject = stream
      await video.play()
      if (this.destroyed) return
      this.torch.set(false)
      this.torchAvailable.set('torch' in (this.getTrack()?.getCapabilities?.() ?? {}))
      this.state.set('RUNNING')
      this.zone.runOutsideAngular(() => this.schedule())
    } catch (e) {
      this.stop()
      this.state.set(e instanceof DOMException && e.name === 'NotAllowedError' ? 'DENIED' : 'UNAVAILABLE')
    }
  }

  async toggleTorch() {
    const torch = !this.torch()
    try {
      await this.getTrack()?.applyConstraints({ advanced: [{ torch } as MediaTrackConstraintSet] })
      this.torch.set(torch)
    } catch {
      this.torchAvailable.set(false)
    }
  }

  private async loadDecoder(): Promise<Decoder> {
    const { default: jsQR } = await import('jsqr')
    return (data, width, height) => jsQR(data, width, height, { inversionAttempts: 'dontInvert' })?.data
  }

  private schedule() {
    this.timer = setTimeout(() => {
      this.scan()
      if (this.stream) this.schedule()
    }, SCAN_INTERVAL)
  }

  private scan() {
    if (this.paused()) return
    const code = this.readCode()
    if (code && code !== this.lastCode) this.zone.run(() => this.scanned.emit(code))
    this.lastCode = code
  }

  private readCode(): string | undefined {
    const video = this.video().nativeElement
    if (!this.decode || !video.videoWidth) return undefined
    const scale = Math.min(1, MAX_SCAN_SIZE / Math.max(video.videoWidth, video.videoHeight))
    this.canvas.width = Math.round(video.videoWidth * scale)
    this.canvas.height = Math.round(video.videoHeight * scale)
    const context = this.canvas.getContext('2d', { willReadFrequently: true })
    if (!context) return undefined
    context.drawImage(video, 0, 0, this.canvas.width, this.canvas.height)
    const image = context.getImageData(0, 0, this.canvas.width, this.canvas.height)
    return this.decode(image.data, image.width, image.height) || undefined
  }

  private getTrack(): MediaStreamTrack | undefined {
    return this.stream?.getVideoTracks()[0]
  }

  private stop() {
    clearTimeout(this.timer)
    this.stream?.getTracks().forEach((t) => t.stop())
    this.stream = undefined
  }
}
