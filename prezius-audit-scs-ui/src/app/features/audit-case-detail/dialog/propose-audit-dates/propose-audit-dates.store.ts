import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { catchError, EMPTY, finalize, map, Observable, tap } from 'rxjs';
import { AuditSchedulingService, ProposeAuditDatesRequestDto } from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';

interface ProposeAuditDatesState {
  pending: boolean;
  error: HttpErrorResponse | null;
}

export const ProposeAuditDatesStore = signalStore(
  withState<ProposeAuditDatesState>({ pending: false, error: null }),
  withMethods(store => {
    const detailStore = inject(AuditCaseDetailStore);
    const schedulingService = inject(AuditSchedulingService);

    const proposeAuditDates = (request: ProposeAuditDatesRequestDto): Observable<void> => {
      if (store.pending()) {
        return EMPTY;
      }

      patchState(store, { pending: true, error: null });
      return schedulingService.proposeAuditDates(detailStore.auditCaseId(), request).pipe(
        tap((): void => detailStore.reload()),
        map((): void => undefined),
        catchError((error: unknown) => {
          const httpError: HttpErrorResponse =
            error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error });
          patchState(store, { error: httpError });
          return EMPTY;
        }),
        finalize((): void => patchState(store, { pending: false }))
      );
    };

    return { proposeAuditDates };
  })
);
