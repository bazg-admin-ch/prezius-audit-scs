import { Component, computed, effect, inject, input } from '@angular/core';
import { TranslateModule } from '@ngx-translate/core';
import {
  QdButtonModule,
  QdSectionConfig,
  QdSectionModule,
  QdSpinnerModule,
  QdTableConfig,
  QdTableData,
  QdTableModule
} from '@quadrel-enterprise-ui/framework';
import { AuditCaseDetailDto, AuditStatus, ProgressStepDto } from '../../../modules/openapi';
import { AuditProgressStore } from './audit-progress.store';

type ProgressColumn = 'status' | 'action' | 'details';

@Component({
  selector: 'app-audit-progress-table',
  standalone: true,
  imports: [TranslateModule, QdButtonModule, QdSectionModule, QdSpinnerModule, QdTableModule],
  providers: [AuditProgressStore],
  templateUrl: './audit-progress-table.html'
})
export class AuditProgressTable {
  readonly auditCase = input.required<AuditCaseDetailDto>();
  protected readonly store = inject(AuditProgressStore);
  private readonly loadProgress = effect((): void => {
    this.store.load(this.auditCase().id);
  });

  protected readonly sectionConfig: QdSectionConfig = { title: { i18n: 'i18n.detail.progress.title' } };
  protected readonly tableConfig: QdTableConfig<ProgressColumn> = {
    uid: 'audit-progress-table',
    columns: [
      { column: 'status', type: 'icon' },
      { column: 'action', type: 'text', options: { isTranslated: true } },
      { column: 'details', type: 'text', options: { isTranslated: true } }
    ],
    whichColumnFillsWidth: 'main',
    mainColumn: 'details',
    i18ns: 'i18n.detail.progress.table'
  };

  protected readonly data = computed<QdTableData<ProgressColumn>>(() =>
    this.store.steps().map((step: ProgressStepDto) => ({
      uid: step.labelKey,
      status: this.icon(step.stepState),
      action:
        step.labelKey === 'scheduleAuditDate' &&
        step.stepState === ProgressStepDto.StepStateEnum.Active &&
        this.auditCase().status === AuditStatus.ReviewingDocuments
          ? 'checkAuditDate'
          : step.labelKey,
      details:
        step.stepState === ProgressStepDto.StepStateEnum.Completed ? 'completed' : `${step.labelKey}.${step.stepState}`
    }))
  );

  protected reload(): void {
    this.store.load(this.auditCase().id);
  }

  private icon(state: ProgressStepDto.StepStateEnum): string {
    switch (state) {
      case ProgressStepDto.StepStateEnum.Completed:
        return 'checkmark';
      case ProgressStepDto.StepStateEnum.Active:
        return 'arrowRightLight';
      case ProgressStepDto.StepStateEnum.Upcoming:
        return 'circle';
    }
  }
}
