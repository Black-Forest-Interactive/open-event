import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./lineup-board/lineup-board.component').then((m) => m.LineupBoardComponent)
  }
]
