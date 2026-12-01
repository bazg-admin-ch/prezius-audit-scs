import { Component, Input, output, ViewEncapsulation } from '@angular/core';
import { QdIconModule, QdPageInfoBannerConfig } from '@quadrel-enterprise-ui/framework';

@Component({
  selector: 'app-info-banner',
  standalone: true,
  imports: [QdIconModule],
  templateUrl: './info-banner.html',
  styleUrl: './info-banner.scss',
  encapsulation: ViewEncapsulation.None,
  host: { '[class]': '"info-banner-" + state' }
})
export class InfoBanner {
  @Input() state: QdPageInfoBannerConfig['state'] = 'warning';
  @Input() title: string | null = null;
  @Input() text: string | null = null;
  @Input() actionEnabled: boolean = false;
  readonly actionSelected = output<void>();

  protected get renderedText(): string | null {
    return this.actionEnabled
      ? this.text
      : (this.text?.replace(/<a href="#audit-info-banner-action">([\s\S]*?)<\/a>/g, '$1') ?? null);
  }

  protected selectAction(event: MouseEvent): void {
    const link: HTMLAnchorElement | null =
      event.target instanceof Element ? event.target.closest('a[href="#audit-info-banner-action"]') : null;
    if (!link) {
      return;
    }
    event.preventDefault();
    if (this.actionEnabled) {
      this.actionSelected.emit();
    }
  }

  getIcon(): string {
    switch (this.state) {
      case 'positive':
      case 'info':
        return 'checkCircleSolid';
      case 'critical':
        return 'exclamationCircleSolid';
      case 'warning':
      default:
        return 'warningHexFilled';
    }
  }
}
