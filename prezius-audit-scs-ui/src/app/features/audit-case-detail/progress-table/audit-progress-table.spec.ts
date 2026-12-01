import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DebugElement, signal, WritableSignal } from '@angular/core';
import { By } from '@angular/platform-browser';
import { QdIconComponent } from '@quadrel-enterprise-ui/framework';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { StoreModule } from '@ngrx/store';
import { AuditCaseDetailDto, AuditOrigin, AuditStatus, LegalBasis, ProgressStepDto } from '../../../modules/openapi';
import de from '../../../../assets/i18n/de.json';
import en from '../../../../assets/i18n/en.json';
import fr from '../../../../assets/i18n/fr.json';
import itTranslations from '../../../../assets/i18n/it.json';
import { AuditProgressTable } from './audit-progress-table';
import { AuditProgressStore } from './audit-progress.store';

interface ProgressStoreMock {
  readonly steps: WritableSignal<ProgressStepDto[]>;
  readonly loading: WritableSignal<boolean>;
  readonly error: WritableSignal<HttpErrorResponse | null>;
  readonly load: jest.Mock<void, [string]>;
}

describe(AuditProgressTable.name, (): void => {
  let fixture: ComponentFixture<AuditProgressTable>;
  let progressStore: ProgressStoreMock;
  let translate: TranslateService;
  const detail: AuditCaseDetailDto = {
    id: 'audit-1',
    status: AuditStatus.ReviewingDocuments,
    auditOn: '2027-01-15',
    businessId: 'AUD-1',
    businessPartner: { id: 'bp-1', name: 'Swiss Precision' },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual
  };
  const steps: ProgressStepDto[] = [
    { labelKey: 'scheduleAuditDate', stepState: ProgressStepDto.StepStateEnum.Completed },
    { labelKey: 'submitAuditDocuments', stepState: ProgressStepDto.StepStateEnum.Active },
    { labelKey: 'performAudit', stepState: ProgressStepDto.StepStateEnum.Upcoming }
  ];

  beforeEach(async (): Promise<void> => {
    progressStore = {
      steps: signal<ProgressStepDto[]>([]),
      loading: signal(false),
      error: signal<HttpErrorResponse | null>(null),
      load: jest.fn()
    };
    await TestBed.configureTestingModule({
      imports: [AuditProgressTable, StoreModule.forRoot({}), TranslateModule.forRoot()]
    })
      .overrideComponent(AuditProgressTable, {
        remove: { providers: [AuditProgressStore] },
        add: { providers: [{ provide: AuditProgressStore, useValue: progressStore }] }
      })
      .compileComponents();
    translate = TestBed.inject(TranslateService);
    for (const [language, dictionary] of Object.entries({ de, en, fr, it: itTranslations })) {
      translate.setTranslation(language, dictionary);
    }
    translate.use('de');
    fixture = TestBed.createComponent(AuditProgressTable);
    fixture.componentRef.setInput('auditCase', detail);
    fixture.detectChanges();
  });

  afterEach((): void => fixture.destroy());

  function icons(): string[] {
    return fixture.debugElement
      .queryAll(By.css('qd-table qd-icon'))
      .map((element: DebugElement): string => (element.componentInstance as QdIconComponent).icon);
  }

  it('should show a loading indicator without a table while progress is loading', (): void => {
    progressStore.loading.set(true);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[data-test-id="audit-progress-loading"]')).not.toBeNull();
    expect(element.querySelector('qd-table')).toBeNull();
  });

  it('should ask the store to load progress for the current audit', (): void => {
    expect(progressStore.load).toHaveBeenCalledTimes(1);
    expect(progressStore.load).toHaveBeenCalledWith(detail.id);
  });

  it('should ask the store to reload progress when the audit detail input changes', (): void => {
    fixture.componentRef.setInput('auditCase', { ...detail });
    fixture.detectChanges();
    expect(progressStore.load).toHaveBeenNthCalledWith(2, detail.id);

    fixture.componentRef.setInput('auditCase', { ...detail, id: 'audit-2' });
    fixture.detectChanges();
    expect(progressStore.load).toHaveBeenNthCalledWith(3, 'audit-2');
  });

  it('should not render a table when the store has no progress steps', (): void => {
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('qd-table')).toBeNull();
  });

  it('should render the document-review copy and all three progress symbols', (): void => {
    progressStore.steps.set(steps);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.textContent).toContain('Fortschritt');
    expect(element.textContent).toContain('Termin vereinbaren');
    expect(element.textContent).toContain('Dieser Schritt wurde abgeschlossen.');
    expect(element.textContent).toContain('Audit-Nachweise einreichen');
    expect(element.textContent).toContain(
      'Bitte laden Sie die geforderten Nachweise hoch und reichen diese anschliessend zur Prüfung ein'
    );
    expect(element.textContent).toContain('Audit durchführen');
    expect(element.textContent).toContain('Am vereinbarten Termin führen wir das Audit gemeinsam mit Ihnen durch.');
    expect(icons()).toEqual(['checkmark', 'arrowRightLight', 'circle']);
  });

  it('should show two active rows when documents are required during an ongoing audit', (): void => {
    fixture.componentRef.setInput('auditCase', { ...detail, status: AuditStatus.AuditOngoing });
    progressStore.steps.set([
      steps[0],
      steps[1],
      { labelKey: 'performAudit', stepState: ProgressStepDto.StepStateEnum.Active }
    ]);
    fixture.detectChanges();
    expect(icons()).toEqual(['checkmark', 'arrowRightLight', 'arrowRightLight']);
  });

  it('should explain the upcoming document submission during initial planning', (): void => {
    fixture.componentRef.setInput('auditCase', { ...detail, status: AuditStatus.Planning, auditOn: undefined });
    progressStore.steps.set([
      { labelKey: 'scheduleAuditDate', stepState: ProgressStepDto.StepStateEnum.Active },
      { labelKey: 'submitAuditDocuments', stepState: ProgressStepDto.StepStateEnum.Upcoming },
      steps[2]
    ]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.textContent).toContain(
      'Das Zentralamt der Edelmetallkontrolle nimmt Kontakt mit Ihnen auf, um einen Termin zu vereinbaren.'
    );
    expect(element.textContent).toContain(
      'Sobald der Termin feststeht, informieren wir Sie umgehend über alle Nachweise, die Sie für die Prüfung benötigen.'
    );
  });

  it('should use the check-appointment label when rescheduling', (): void => {
    progressStore.steps.set([{ labelKey: 'scheduleAuditDate', stepState: ProgressStepDto.StepStateEnum.Active }]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.textContent).toContain('Termin prüfen');
  });

  it('should update the progress copy when the language changes', (): void => {
    progressStore.steps.set(steps);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    for (const [language, expected] of [
      ['fr', 'Progression'],
      ['it', 'Avanzamento'],
      ['en', 'Progress']
    ]) {
      translate.use(language);
      fixture.detectChanges();
      expect(element.textContent).toContain(expected);
      expect(element.textContent).not.toContain('i18n.detail.progress.');
    }
  });

  it('should show the store error and ask the store to reload when the user retries', (): void => {
    progressStore.error.set(new HttpErrorResponse({ status: 503 }));
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[role="alert"]')).not.toBeNull();
    expect(element.querySelector('qd-table')).toBeNull();
    element.querySelector<HTMLButtonElement>('button')?.click();
    expect(progressStore.load).toHaveBeenCalledTimes(2);
    expect(progressStore.load).toHaveBeenLastCalledWith(detail.id);

    progressStore.error.set(null);
    progressStore.steps.set(steps);
    fixture.detectChanges();
    expect(element.querySelector('[role="alert"]')).toBeNull();
    expect(element.querySelector('qd-table')).not.toBeNull();
  });
});
