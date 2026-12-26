import { Component, inject, output, ChangeDetectionStrategy } from '@angular/core'
import { MatFormFieldModule } from '@angular/material/form-field'
import { FormBuilder, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButtonModule } from '@angular/material/button'
import { MatSelectModule } from '@angular/material/select'
import { MatInput } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'
import { FeedbackChangeRequest } from '@open-event/core'

@Component({
  selector: 'lib-feedback-form',
  imports: [MatFormFieldModule, MatButtonModule, MatSelectModule, ReactiveFormsModule, MatInput, TranslatePipe],
  templateUrl: './feedback-form.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './feedback-form.component.scss'
})
export class FeedbackFormComponent {
  request = output<FeedbackChangeRequest>()
  private fb = inject(FormBuilder)
  feedbackForm: FormGroup = this.fb.group({
    description: ['', [Validators.required, Validators.minLength(10)]],
    topic: ['', Validators.required],
    rating: [3, [Validators.min(1), Validators.max(5)]]
  })

  readonly ratings = [1, 2, 3, 4, 5]
  readonly rating = this.feedbackForm.get('rating') as FormControl<number>

  onSubmit(): void {
    if (this.feedbackForm.valid) {
      const v = this.feedbackForm.value
      this.request.emit(new FeedbackChangeRequest('', v.description, v.topic, [], v.rating))
      this.onReset()
    }
  }

  onReset(): void {
    this.feedbackForm.reset()
    this.feedbackForm.patchValue({ rating: 3 })
  }
}
