import { Component, inject, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { FeatureFlagStore } from '../../shared/store/feature-flag.store';

@Component({
  selector: 'app-layout',
  templateUrl: './layout.html',
  styleUrls: ['./layout.scss'],
  standalone: true,
  imports: [RouterOutlet]
})
export class Layout implements OnInit {
  private readonly featureFlagStore = inject(FeatureFlagStore);

  ngOnInit(): void {
    this.featureFlagStore.load();
  }
}
