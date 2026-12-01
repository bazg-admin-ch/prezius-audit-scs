import { TestBed } from '@angular/core/testing';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { of } from 'rxjs';
import { AuthorizationService } from './authorization.service';

describe(AuthorizationService.name, () => {
  let authorizationService: AuthorizationService;
  let qdAuthorizationService: {
    getPartnersMatchingRole: jest.Mock;
    hasRoleForAllPartners: jest.Mock;
  };

  beforeEach(() => {
    qdAuthorizationService = {
      getPartnersMatchingRole: jest.fn().mockReturnValue(of([])),
      hasRoleForAllPartners: jest.fn().mockReturnValue(of(false))
    };
    TestBed.configureTestingModule({
      providers: [AuthorizationService, { provide: QdAuthorizationService, useValue: qdAuthorizationService }]
    });
    authorizationService = TestBed.inject(AuthorizationService);
  });

  it('returns the single authorized business partner id', done => {
    qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['bp-1']));

    authorizationService.getAuthorizedBusinessPartnerId().subscribe(businessPartnerId => {
      expect(businessPartnerId).toBe('bp-1');
      expect(qdAuthorizationService.getPartnersMatchingRole).toHaveBeenCalledWith({
        system: 'prezius',
        resource: 'auditcase',
        operation: 'read'
      });
      done();
    });
  });

  it('returns null when multiple business partner ids are authorized', done => {
    qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['bp-1', 'bp-2']));

    authorizationService.getAuthorizedBusinessPartnerId().subscribe(businessPartnerId => {
      expect(businessPartnerId).toBeNull();
      done();
    });
  });

  it('returns employee authorization from the audit case role', done => {
    qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(true));

    authorizationService.isAuthorizedAsEmployee().subscribe(authorized => {
      expect(authorized).toBe(true);
      expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenCalledWith({
        condition: 'all',
        operation: 'read',
        resource: 'auditcase',
        system: 'prezius',
        tenant: '{any}'
      });
      done();
    });
  });

  it.each(['create', 'delete'] as const)(
    'givenGlobalOperationRole_whenCheckingPermission_thenRequestsGlobalAuditCaseRole (%s)',
    (operation: 'create' | 'delete', done): void => {
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(true));
      const result =
        operation === 'create' ? authorizationService.canCreateAuditCase() : authorizationService.canDeleteAuditCase();
      result.subscribe((authorized: boolean): void => {
        expect(authorized).toBe(true);
        expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenCalledWith({
          condition: 'all',
          operation,
          resource: 'auditcase',
          system: 'prezius',
          tenant: '{any}'
        });
        expect(qdAuthorizationService.getPartnersMatchingRole).not.toHaveBeenCalled();
        done();
      });
    }
  );

  it.each(['create', 'delete'] as const)(
    'givenPartnerScopedOrMissingRole_whenCheckingOperation_thenDoesNotGrantGlobalPermission (%s)',
    (operation: 'create' | 'delete', done): void => {
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['1000131412']));
      const result =
        operation === 'create' ? authorizationService.canCreateAuditCase() : authorizationService.canDeleteAuditCase();
      result.subscribe((authorized: boolean): void => {
        expect(authorized).toBe(false);
        done();
      });
    }
  );
});
