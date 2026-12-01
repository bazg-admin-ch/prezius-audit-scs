import { TestBed } from '@angular/core/testing';
import { QdFilterPostBodyCategory, QdSortDirection } from '@quadrel-enterprise-ui/framework';
import { firstValueFrom, of, Subject } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import {
  AuditCaseLifecycleService,
  EligibleBusinessPartnerDto,
  LegalBasis,
  UIInfoService
} from '../../modules/openapi';
import { OverviewSearchParameters, OverviewStore } from './overview.store';

describe(OverviewStore.name, () => {
  beforeEach((): void => {
    TestBed.configureTestingModule({ providers: [{ provide: AuditCaseLifecycleService, useValue: {} }] });
  });

  it('givenEligibilityRequest_whenLoadingThenFailingAndRetrying_thenPreservesExplicitLoadingAndErrorStates', (): void => {
    const response = new Subject<EligibleBusinessPartnerDto[]>();
    const getEligibleBusinessPartners = jest.fn().mockReturnValue(response);
    TestBed.configureTestingModule({
      providers: [OverviewStore, { provide: UIInfoService, useValue: { getEligibleBusinessPartners } }]
    });
    const store = TestBed.inject(OverviewStore);
    store.loadEligiblePartners();
    expect(store.eligiblePartnersLoading()).toBe(true);
    const error = new HttpErrorResponse({ status: 503 });
    response.error(error);
    expect(store.eligiblePartnersLoading()).toBe(false);
    expect(store.eligiblePartnersError()).toBe(error);
    expect(store.eligiblePartnersLoaded()).toBe(false);
    getEligibleBusinessPartners.mockReturnValue(of([]));
    store.loadEligiblePartners();
    expect(store.eligiblePartners()).toEqual([]);
    expect(store.eligiblePartnersLoaded()).toBe(true);
    expect(store.eligiblePartnersError()).toBeNull();
  });

  it('givenOutdatedEligibilityRequest_whenReloading_thenIgnoresPreviousResponse', (): void => {
    const first = new Subject<EligibleBusinessPartnerDto[]>();
    const second = new Subject<EligibleBusinessPartnerDto[]>();
    const getEligibleBusinessPartners = jest.fn().mockReturnValueOnce(first).mockReturnValueOnce(second);
    TestBed.configureTestingModule({
      providers: [OverviewStore, { provide: UIInfoService, useValue: { getEligibleBusinessPartners } }]
    });
    const store = TestBed.inject(OverviewStore);
    store.loadEligiblePartners();
    store.loadEligiblePartners();
    second.next([{ businessPartnerId: '1000131412', name: 'Current' }]);
    first.next([{ businessPartnerId: '1000000000', name: 'Outdated' }]);
    expect(store.eligiblePartners()).toEqual([{ businessPartnerId: '1000131412', name: 'Current' }]);
  });

  it('clearsLoadingWhenPartnerRefreshIsCancelled', (): void => {
    const response = new Subject<EligibleBusinessPartnerDto[]>();
    TestBed.configureTestingModule({
      providers: [OverviewStore, { provide: UIInfoService, useValue: { getEligibleBusinessPartners: () => response } }]
    });
    const store = TestBed.inject(OverviewStore);
    const subscription = store.refreshEligiblePartners().subscribe();
    expect(store.eligiblePartnersLoading()).toBe(true);
    subscription.unsubscribe();
    expect(store.eligiblePartnersLoading()).toBe(false);
  });

  it('givenLoadedPartnerChoices_whenRefreshing_thenDoesNotTemporarilyRemoveExistingFilterOptions', (): void => {
    const partners: EligibleBusinessPartnerDto[] = [{ businessPartnerId: '1000131412', name: 'Gold AG' }];
    const pending: Subject<EligibleBusinessPartnerDto[]> = new Subject<EligibleBusinessPartnerDto[]>();
    const getEligibleBusinessPartners: jest.Mock = jest
      .fn()
      .mockReturnValueOnce(of(partners))
      .mockReturnValueOnce(pending);
    TestBed.configureTestingModule({
      providers: [OverviewStore, { provide: UIInfoService, useValue: { getEligibleBusinessPartners } }]
    });
    const store = TestBed.inject(OverviewStore);
    store.loadEligiblePartners();
    store.loadEligiblePartners();
    expect(store.eligiblePartnersLoading()).toBe(true);
    expect(store.eligiblePartners()).toEqual(partners);
    pending.next([]);
    expect(store.eligiblePartners()).toEqual([]);
    expect(store.eligiblePartnersLoading()).toBe(false);
  });

  it.each([{ categories: [] }, { categories: [{ category: 'businessPartnerId', items: ['1000131412'] }] }])(
    'givenOptionalSelectedPartner_whenSearchingAuditCases_thenSendsOnlyExplicitIdFilter (%j)',
    ({ categories }: { readonly categories: QdFilterPostBodyCategory[] }): void => {
      const searchAuditCases: jest.Mock = jest.fn().mockReturnValue(of({}));
      TestBed.configureTestingModule({
        providers: [OverviewStore, { provide: UIInfoService, useValue: { searchAuditCases } }]
      });
      const store = TestBed.inject(OverviewStore);
      const parameters: OverviewSearchParameters = {
        filter: { uid: 'overview', categories },
        page: 0,
        size: 10,
        sort: []
      };
      store.searchAuditCases(parameters);
      expect(searchAuditCases).toHaveBeenCalledWith(JSON.stringify(parameters.filter), '', 0, 10);
      expect(searchAuditCases.mock.calls[0][0]).not.toContain('Gold AG');
    }
  );

  it('givenValidCreateInput_whenCreating_thenPassesIdsAndLegalBasisToApi', async (): Promise<void> => {
    const createManualAuditCase = jest.fn().mockReturnValue(of({ id: 'created-uuid' }));
    TestBed.overrideProvider(AuditCaseLifecycleService, { useValue: { createManualAuditCase } });
    TestBed.configureTestingModule({ providers: [OverviewStore, { provide: UIInfoService, useValue: {} }] });
    const store = TestBed.inject(OverviewStore);
    const request = { businessPartnerId: '1000131412', legalBasis: LegalBasis.Gwg };
    expect(await firstValueFrom(store.createManualAuditCase(request))).toEqual({ id: 'created-uuid' });
    expect(createManualAuditCase).toHaveBeenCalledWith(request);
  });

  it('searches audit cases with the table parameters', () => {
    const searchAuditCases = jest.fn().mockReturnValue(of({}));
    TestBed.configureTestingModule({
      providers: [OverviewStore, { provide: UIInfoService, useValue: { searchAuditCases } }]
    });
    const store = TestBed.inject(OverviewStore);
    const parameters: OverviewSearchParameters = {
      filter: { uid: 'overview', categories: [] },
      page: 1,
      size: 25,
      sort: [{ column: 'auditOn', direction: 1 }]
    };

    store.searchAuditCases(parameters);

    expect(searchAuditCases).toHaveBeenCalledWith(
      JSON.stringify(parameters.filter),
      'sort=auditOn,asc',
      parameters.page,
      parameters.size
    );
  });

  it.each([
    ['lastAuditCase', QdSortDirection.ASC, 'sort=lastAuditCase,asc'],
    ['lastAuditCase', QdSortDirection.DESC, 'sort=lastAuditCase,desc'],
    ['openActions', QdSortDirection.ASC, 'sort=openActions,asc'],
    ['openActions', QdSortDirection.DESC, 'sort=openActions,desc']
  ] as const)('givenTableSort_whenSearching_thenSerializesSortForBackend (%s)', (column, direction, expectedSort) => {
    const searchAuditCases = jest.fn().mockReturnValue(of({}));
    TestBed.configureTestingModule({
      providers: [OverviewStore, { provide: UIInfoService, useValue: { searchAuditCases } }]
    });
    const store = TestBed.inject(OverviewStore);
    const parameters: OverviewSearchParameters = {
      filter: { uid: 'overview', categories: [] },
      page: 0,
      size: 10,
      sort: [{ column, direction }]
    };

    store.searchAuditCases(parameters);

    expect(searchAuditCases).toHaveBeenCalledWith(
      JSON.stringify(parameters.filter),
      expectedSort,
      parameters.page,
      parameters.size
    );
  });
});
