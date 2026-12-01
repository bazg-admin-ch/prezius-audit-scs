import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { catchError, EMPTY, finalize, map, Observable, pipe, Subject, switchMap, takeUntil, tap } from 'rxjs';
import {
  ActionItemDto,
  AuditCaseDetailDto,
  AuditCaseDetailService,
  AuditCaseDocumentReviewService,
  AuditCaseLifecycleService,
  CancelAuditCaseRequestDto,
  GetActionListResponseDto,
  InfoBannerKey,
  InfoBannerResponseDto,
  UpdateAuditDateRequest,
  UIInfoService
} from '../../modules/openapi';

interface AuditCaseDetailState {
  auditCaseId: string;
  detail: AuditCaseDetailDto | null;
  actions: ActionItemDto[];
  detailLoaded: boolean;
  actionsLoaded: boolean;
  detailError: HttpErrorResponse | null;
  actionsError: HttpErrorResponse | null;
  bannerKeys: InfoBannerKey[];
  bannerLoaded: boolean;
  bannerError: HttpErrorResponse | null;
  auditDateUpdatePending: boolean;
  auditDateUpdateError: HttpErrorResponse | null;
  cancelAuditPending: boolean;
  cancelAuditError: HttpErrorResponse | null;
}

const initialState: AuditCaseDetailState = {
  auditCaseId: '',
  detail: null,
  actions: [],
  detailLoaded: false,
  actionsLoaded: false,
  detailError: null,
  actionsError: null,
  bannerKeys: [],
  bannerLoaded: false,
  bannerError: null,
  auditDateUpdatePending: false,
  auditDateUpdateError: null,
  cancelAuditPending: false,
  cancelAuditError: null
};

export const AuditCaseDetailStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withMethods(store => {
    const auditCaseDetailService = inject(AuditCaseDetailService);
    const auditCaseLifecycleService = inject(AuditCaseLifecycleService);
    const auditCaseDocumentReviewService = inject(AuditCaseDocumentReviewService);
    const uiInfoService: UIInfoService = inject(UIInfoService);
    const cycleChanged: Subject<void> = new Subject<void>();

    const loadDetail = rxMethod<void>(
      pipe(
        tap((): void => patchState(store, { detail: null, detailLoaded: false, detailError: null })),
        switchMap(() =>
          auditCaseDetailService.getAuditCase(store.auditCaseId()).pipe(
            takeUntil(cycleChanged),
            tap((detail: AuditCaseDetailDto) => {
              patchState(store, {
                detail,
                detailLoaded: true,
                detailError: null
              });
            }),
            catchError((error: unknown) => {
              const httpError = error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error });
              patchState(store, {
                detail: null,
                detailLoaded: false,
                detailError: httpError
              });
              return EMPTY;
            })
          )
        )
      )
    );

    const loadActions = rxMethod<void>(
      pipe(
        tap((): void => patchState(store, { actions: [], actionsLoaded: false, actionsError: null })),
        switchMap(() =>
          auditCaseDetailService.getAuditCaseActions(store.auditCaseId()).pipe(
            takeUntil(cycleChanged),
            tap((response: GetActionListResponseDto) => {
              patchState(store, {
                actions: response.actions,
                actionsLoaded: true,
                actionsError: null
              });
            }),
            catchError((error: unknown) => {
              const httpError = error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error });
              patchState(store, {
                actions: [],
                actionsLoaded: false,
                actionsError: httpError
              });
              return EMPTY;
            })
          )
        )
      )
    );

    const loadBanner = rxMethod<void>(
      pipe(
        tap((): void => patchState(store, { bannerKeys: [], bannerLoaded: false, bannerError: null })),
        switchMap(() =>
          uiInfoService.getAuditCaseInfoBanner(store.auditCaseId()).pipe(
            takeUntil(cycleChanged),
            tap((response: InfoBannerResponseDto): void => {
              patchState(store, { bannerKeys: response.bannerKeys, bannerLoaded: true, bannerError: null });
            }),
            catchError((error: unknown) => {
              const httpError: HttpErrorResponse =
                error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error });
              patchState(store, { bannerKeys: [], bannerLoaded: false, bannerError: httpError });
              return EMPTY;
            })
          )
        )
      )
    );

    const setAuditCaseId = (auditCaseId: string): void => {
      cycleChanged.next();
      patchState(store, {
        auditCaseId,
        detail: null,
        actions: [],
        detailLoaded: false,
        actionsLoaded: false,
        detailError: null,
        actionsError: null,
        bannerKeys: [],
        bannerLoaded: false,
        bannerError: null,
        auditDateUpdatePending: false,
        auditDateUpdateError: null,
        cancelAuditPending: false,
        cancelAuditError: null
      });
    };

    const reload = (): void => {
      cycleChanged.next();
      patchState(store, {
        detail: null,
        actions: [],
        bannerKeys: [],
        detailLoaded: false,
        actionsLoaded: false,
        bannerLoaded: false,
        detailError: null,
        actionsError: null,
        bannerError: null,
        cancelAuditError: null
      });
      loadDetail();
      loadActions();
      loadBanner();
    };

    const updateAuditDate = (request: UpdateAuditDateRequest): Observable<void> => {
      patchState(store, {
        auditDateUpdatePending: true,
        auditDateUpdateError: null
      });

      return auditCaseLifecycleService.updateAuditDate(store.auditCaseId(), request).pipe(
        tap((): void => reload()),
        map((): void => undefined),
        catchError((error: unknown) => {
          const httpError: HttpErrorResponse =
            error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error });
          patchState(store, {
            auditDateUpdateError: httpError
          });
          return EMPTY;
        }),
        finalize((): void => {
          patchState(store, {
            auditDateUpdatePending: false
          });
        })
      );
    };

    const cancelAuditCase = (request: CancelAuditCaseRequestDto): Observable<void> => {
      patchState(store, {
        cancelAuditPending: true,
        cancelAuditError: null
      });

      return auditCaseLifecycleService.cancelAuditCase(store.auditCaseId(), request).pipe(
        tap((): void => reload()),
        map((): void => undefined),
        catchError((error: unknown) => {
          const httpError: HttpErrorResponse =
            error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error });
          patchState(store, {
            cancelAuditError: httpError
          });
          return EMPTY;
        }),
        finalize((): void => {
          patchState(store, {
            cancelAuditPending: false
          });
        })
      );
    };

    const startAudit = (): Observable<{}> => auditCaseLifecycleService.startAuditCase(store.auditCaseId());

    const closeAudit = (auditCaseId: string): Observable<void> =>
      auditCaseLifecycleService.closeAuditCase(auditCaseId).pipe(map((): void => undefined));

    const submitDocumentsForReview = (): Observable<void> =>
      auditCaseDocumentReviewService.submitDocumentsForReview(store.auditCaseId()).pipe(
        map((): void => undefined),
        tap((): void => reload()),
        catchError((): Observable<never> => {
          reload();
          return EMPTY;
        })
      );

    return {
      loadDetail,
      loadActions,
      loadBanner,
      setAuditCaseId,
      reload,
      startAudit,
      closeAudit,
      submitDocumentsForReview,
      updateAuditDate,
      cancelAuditCase
    };
  })
);
