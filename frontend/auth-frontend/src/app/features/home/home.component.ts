import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { InstanceConfigService } from '../../services/instance-config.service';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './home.component.html',
  styleUrl: './home.component.css',
})
export class HomeComponent {
  readonly instance = inject(InstanceConfigService);
}
