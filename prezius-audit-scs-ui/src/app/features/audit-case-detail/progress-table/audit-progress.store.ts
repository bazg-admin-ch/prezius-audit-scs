import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { catchError, EMPTY, pipe, switchMap, tap } from 'rxjs';
import { AuditCaseProgressTableResponseDto, ProgressStepDto, UIInfoService } from '../../../modules/openapi';

interface AuditProgressState {
  readonly steps: ProgressStepDto[];
  readonly loading: boolean;
  readonly error: HttpErrorResponse | null;
}

export const AuditProgressStore = signalStore(
  withState<AuditProgressState>({ steps: [], loading: false, error: null }),
  withMethods(store => {
    const uiInfoService: UIInfoService = inject(UIInfoService);
    const load = rxMethod<string>(
      pipe(
        tap((): void => patchState(store, { steps: [], loading: true, error: null })),
        switchMap((auditCaseId: string) =>
          uiInfoService.getAuditCaseProgressTable(auditCaseId).pipe(
            tap((response: AuditCaseProgressTableResponseDto): void =>
              patchState(store, { steps: response.steps, loading: false })
            ),
            catchError((error: unknown) => {
              patchState(store, {
                steps: [],
                loading: false,
                error: error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error })
              });
              return EMPTY;
            })
          )
        )
      )
    );
    return { load };
  })
);
