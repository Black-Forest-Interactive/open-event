import { ChangeDetectionStrategy, Component, DestroyRef, effect, ElementRef, inject, input, output, viewChild } from '@angular/core'
import * as L from 'leaflet'
import { Area } from '@open-event/core'
import { ENVIRONMENT } from '@open-event/shared'

const AREA_COLOR = '#54497d'

@Component({
  selector: 'lib-area-map',
  template: '<div #map class="h-full w-full"></div>',
  styles: ':host { display: block; isolation: isolate; overflow: hidden; }',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AreaMapComponent {
  private environment = inject(ENVIRONMENT)

  areas = input.required<Area[]>()
  selected = input<number>()
  scrollWheelZoom = input(true)
  placeable = input(false)
  picked = output<number>()
  placed = output<{ lat: number; lon: number }>()

  private mapRef = viewChild.required<ElementRef<HTMLDivElement>>('map')
  private map: L.Map | undefined
  private circles = new Map<number, L.Circle>()

  constructor() {
    effect(() => {
      const areas = this.areas()
      const map = this.map ?? this.createMap()
      const changed = areas.length !== this.circles.size || areas.some((a) => !this.circles.has(a.id))
      this.circles.forEach((c) => c.remove())
      this.circles.clear()
      areas.forEach((area) => {
        const circle = L.circle([area.lat, area.lon], { radius: area.radius, color: AREA_COLOR, weight: 2, fillOpacity: 0.16 })
        if (area.name) circle.bindTooltip(escapeHtml(area.name), { permanent: true, direction: 'center' })
        circle.on('click', () => this.picked.emit(area.id))
        circle.addTo(map)
        this.circles.set(area.id, circle)
      })
      if (areas.length === 0) return
      const bounds = L.featureGroup([...this.circles.values()]).getBounds()
      if (changed || !map.getBounds().contains(bounds)) map.fitBounds(bounds, { padding: [24, 24], maxZoom: 14, animate: false })
    })

    effect(() => {
      this.areas()
      const selected = this.selected()
      this.circles.forEach((circle, id) => circle.setStyle({ weight: id === selected ? 4 : 2, fillOpacity: id === selected ? 0.3 : 0.16 }))
    })

    inject(DestroyRef).onDestroy(() => this.map?.remove())
  }

  private createMap(): L.Map {
    const map = L.map(this.mapRef().nativeElement, { center: [51.1657, 10.4515], zoom: 6, zoomControl: false, scrollWheelZoom: this.scrollWheelZoom() })
    L.control.zoom({ position: 'topright' }).addTo(map)
    L.tileLayer(`https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png?key=${this.environment.maps.apiKey}`, {
      attribution: '&copy; OpenStreetMap &copy; CARTO',
      subdomains: 'abcd',
      maxZoom: 19
    }).addTo(map)
    map.on('click', (e) => {
      if (this.placeable()) this.placed.emit({ lat: e.latlng.lat, lon: e.latlng.wrap().lng })
    })
    this.map = map
    return map
  }
}

function escapeHtml(value: string): string {
  const element = document.createElement('span')
  element.textContent = value
  return element.innerHTML
}
