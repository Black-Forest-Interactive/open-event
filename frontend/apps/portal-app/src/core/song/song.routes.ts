import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./song-board/song-board.component').then((m) => m.SongBoardComponent)
  },
  {
    path: 'statistic',
    loadComponent: () => import('./song-statistic/song-statistic.component').then((m) => m.SongStatisticComponent)
  }
]
