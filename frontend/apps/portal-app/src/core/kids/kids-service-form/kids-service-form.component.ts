import { ChangeDetectionStrategy, Component, input } from '@angular/core'
import { ReactiveFormsModule } from '@angular/forms'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'
import { KidsServiceForm } from '../kids.util'

@Component({
  selector: 'portal-kids-service-form',
  templateUrl: './kids-service-form.component.html',
  imports: [ReactiveFormsModule, MatFormFieldModule, MatInput, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsServiceFormComponent {
  form = input.required<KidsServiceForm>()
}
