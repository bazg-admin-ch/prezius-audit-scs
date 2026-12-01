import { inject } from '@angular/core';
import { ResolveFn } from '@angular/router';
import { of, switchMap, take } from 'rxjs';
import { AuthorizationService } from '../../shared/services/authorization.service';
import { OverviewStore } from './overview.store';

export const overviewEligiblePartnersResolver: ResolveFn<void> = () => {
  const authorizationService = inject(AuthorizationService);
  const overviewStore = inject(OverviewStore);
  return authorizationService.isAuthorizedAsEmployee().pipe(
    take(1),
    switchMap((isEmployee: boolean) => (isEmployee ? overviewStore.refreshEligiblePartners() : of(undefined)))
  );
};
