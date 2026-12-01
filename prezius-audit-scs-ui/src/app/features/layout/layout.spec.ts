import { TestBed } from '@angular/core/testing';
import { TranslateModule } from '@ngx-translate/core';

import { Layout } from './layout';
import { FeatureFlagStore } from '../../shared/store/feature-flag.store';

describe(Layout.name, () => {
  it('loads feature flags after initialization', async () => {
    const load = jest.fn();
    await TestBed.configureTestingModule({
      imports: [Layout, TranslateModule.forRoot()],
      providers: [{ provide: FeatureFlagStore, useValue: { load } }]
    }).compileComponents();

    const fixture = TestBed.createComponent(Layout);
    fixture.detectChanges();

    expect(load).toHaveBeenCalled();
  });
});
