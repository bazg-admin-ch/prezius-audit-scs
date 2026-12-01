import { TestBed } from '@angular/core/testing';
import { TranslateModule } from '@ngx-translate/core';

import { ForbiddenPage } from './forbidden-page';

describe(ForbiddenPage.name, () => {
  it('creates the forbidden page', async () => {
    await TestBed.configureTestingModule({
      imports: [ForbiddenPage, TranslateModule.forRoot()]
    }).compileComponents();

    const fixture = TestBed.createComponent(ForbiddenPage);

    expect(fixture.componentInstance).toBeTruthy();
  });
});
