import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { QdFilterPostBodyData, qdSortParameterize, QdTableStateSort } from '@quadrel-enterprise-ui/framework';
import { catchError, finalize, map, Observable, of, pipe, switchMap, tap } from 'rxjs';
import {
  AuditCaseLifecycleService,
  CreateManualAuditCase201Response,
  CreateManualAuditCaseRequestDto,
  EligibleBusinessPartnerDto,
  GetAuditCasesPageResponseDto,
  UIInfoService
} from '../../modules/openapi';

export type OverviewColumn =
  | 'businessId'
  | 'status'
  | 'businessPartnerName'
  | 'lastAuditCase'
  | 'auditOn'
  | 'openActions'
  | 'auditOrigin'
  | 'legalBasis';

export interface OverviewSearchParameters {
  readonly filter: QdFilterPostBodyData;
  readonly page: number;
  readonly size: number;
  readonly sort: QdTableStateSort<OverviewColumn>[];
}

interface OverviewState {
  readonly eligiblePartners: EligibleBusinessPartnerDto[];
  readonly eligiblePartnersLoaded: boolean;
  readonly eligiblePartnersLoading: boolean;
  readonly eligiblePartnersError: HttpErrorResponse | null;
}

export const OverviewStore = signalStore(
  { protectedState: false },
  withState<OverviewState>({
    eligiblePartners: [],
    eligiblePartnersLoaded: false,
    eligiblePartnersLoading: false,
    eligiblePartnersError: null
  }),
  withMethods(store => {
    const uiInfoService = inject(UIInfoService);
    const lifecycleService = inject(AuditCaseLifecycleService);

    const refreshEligiblePartners = (): Observable<void> => {
      patchState(store, { eligiblePartnersLoading: true, eligiblePartnersError: null });
      return uiInfoService.getEligibleBusinessPartners().pipe(
        tap((eligiblePartners: EligibleBusinessPartnerDto[]): void =>
          patchState(store, { eligiblePartners, eligiblePartnersLoaded: true, eligiblePartnersLoading: false })
        ),
        map((): void => undefined),
        catchError((error: unknown) => {
          patchState(store, {
            eligiblePartnersLoading: false,
            eligiblePartnersError: error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error })
          });
          return of(undefined);
        }),
        finalize((): void => patchState(store, { eligiblePartnersLoading: false }))
      );
    };

    const loadEligiblePartners = rxMethod<void>(pipe(switchMap(() => refreshEligiblePartners())));

    const createManualAuditCase = (
      request: CreateManualAuditCaseRequestDto
    ): Observable<CreateManualAuditCase201Response> => lifecycleService.createManualAuditCase(request);

    const searchAuditCases = (params: OverviewSearchParameters): Observable<GetAuditCasesPageResponseDto> =>
      uiInfoService.searchAuditCases(
        JSON.stringify(params.filter),
        qdSortParameterize(params.sort).toQueryString(),
        params.page,
        params.size
      );

    return { searchAuditCases, loadEligiblePartners, refreshEligiblePartners, createManualAuditCase };
  })
);
