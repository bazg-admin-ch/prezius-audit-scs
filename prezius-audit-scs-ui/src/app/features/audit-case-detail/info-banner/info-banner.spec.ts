import { ComponentFixture, TestBed } from '@angular/core/testing';
import { InfoBanner } from './info-banner';

describe(InfoBanner.name, (): void => {
  let component: InfoBanner;
  let fixture: ComponentFixture<InfoBanner>;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({ imports: [InfoBanner] }).compileComponents();
    fixture = TestBed.createComponent(InfoBanner);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('given_no_inputs_when_creating_then_defaults_to_warning_without_title_or_links', (): void => {
    const element: HTMLElement = fixture.nativeElement;
    expect(component.state).toBe('warning');
    expect(component.title).toBeNull();
    expect(component.text).toBeNull();
    expect(element.querySelector('.info-banner-title')?.textContent).toBe('');
    expect(element.querySelector('a')).toBeNull();
    expect(element.querySelector('.info-banner-icon')).not.toBeNull();
  });

  it('given_html_in_title_when_rendering_then_displays_literal_text', (): void => {
    component.title = 'Title with <strong>bold</strong> text';
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.info-banner-title')?.textContent).toBe(component.title);
    expect(element.querySelector('.info-banner-title strong')).toBeNull();
  });

  it('given_complete_html_text_when_rendering_then_preserves_paragraphs_and_formatting', (): void => {
    component.text =
      '<p>Text with <strong>bold</strong> and <em>italic</em>42<sup>bis</sup></p>' +
      '<p>&lt;script&gt;literal&lt;/script&gt;\n[strong]Text[/strong]</p>';
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(
      Array.from(
        element.querySelectorAll('.info-banner-text p'),
        (paragraph: Element): string | null => paragraph.textContent
      )
    ).toEqual(['Text with bold and italic42bis', '<script>literal</script>\n[strong]Text[/strong]']);
    expect(element.querySelector('.info-banner-text strong')?.textContent).toBe('bold');
    expect(element.querySelector('.info-banner-text em')?.textContent).toBe('italic');
    expect(element.querySelector('.info-banner-text sup')?.textContent).toBe('bis');
    expect(element.querySelector('.info-banner-text script')).toBeNull();
  });

  it('given_enabled_action_when_clicking_then_prevents_navigation_and_emits_selection', (): void => {
    component.text = '<p>Bitte <a href="#audit-info-banner-action">prüfen</a></p>';
    component.actionEnabled = true;
    const selection: jest.Mock = jest.fn();
    component.actionSelected.subscribe(selection);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    const link: HTMLAnchorElement | null = element.querySelector('.info-banner-text a');
    expect(link?.textContent).toBe('prüfen');
    expect(link?.getAttribute('href')).toBe('#audit-info-banner-action');
    expect(link?.tabIndex).toBe(0);
    const click: MouseEvent = new MouseEvent('click', { bubbles: true, cancelable: true });
    link?.dispatchEvent(click);
    expect(click.defaultPrevented).toBe(true);
    expect(selection).toHaveBeenCalledTimes(1);
  });

  it('given_disabled_action_when_rendering_and_clicking_then_preserves_plain_text_without_emitting_selection', (): void => {
    component.text = '<p>Bitte <a href="#audit-info-banner-action">prüfen</a></p>';
    const selection: jest.Mock = jest.fn();
    component.actionSelected.subscribe(selection);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.info-banner-text')?.textContent).toBe('Bitte prüfen');
    expect(element.querySelector('.info-banner-text a')).toBeNull();
    element.querySelector<HTMLElement>('.info-banner-text p')?.click();
    expect(selection).not.toHaveBeenCalled();
  });

  it('given_action_disabled_before_render_update_when_clicking_previous_link_then_does_not_emit_selection', (): void => {
    component.text = '<p>Bitte <a href="#audit-info-banner-action">prüfen</a></p>';
    component.actionEnabled = true;
    const selection: jest.Mock = jest.fn();
    component.actionSelected.subscribe(selection);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    const link: HTMLAnchorElement | null = element.querySelector('.info-banner-text a');
    component.actionEnabled = false;
    const click: MouseEvent = new MouseEvent('click', { bubbles: true, cancelable: true });
    link?.dispatchEvent(click);
    expect(click.defaultPrevented).toBe(true);
    expect(selection).not.toHaveBeenCalled();
    fixture.detectChanges();
    expect(element.querySelector('.info-banner-text a')).toBeNull();
    expect(element.querySelector('.info-banner-text')?.textContent).toBe('Bitte prüfen');
  });

  it.each([true, false])(
    'given_nested_action_text_with_enabled_%s_when_clicking_then_preserves_formatting_and_respects_action_state',
    (enabled: boolean): void => {
      component.text = '<p><a href="#audit-info-banner-action"><strong>jetzt\nprüfen</strong></a>, bitte</p>';
      component.actionEnabled = enabled;
      const selection: jest.Mock = jest.fn();
      component.actionSelected.subscribe(selection);
      fixture.detectChanges();
      const element: HTMLElement = fixture.nativeElement;
      const formattedText: HTMLElement | null = element.querySelector('.info-banner-text strong');
      expect(element.querySelector('.info-banner-text')?.textContent).toBe('jetzt\nprüfen, bitte');
      expect(formattedText?.textContent).toBe('jetzt\nprüfen');
      expect(element.querySelectorAll('.info-banner-text a')).toHaveLength(enabled ? 1 : 0);
      formattedText?.click();
      expect(selection).toHaveBeenCalledTimes(enabled ? 1 : 0);
    }
  );

  it('given_plain_text_and_unrelated_link_when_clicking_then_does_not_emit_action', (): void => {
    component.text = '<p>Nur Text</p><a href="#another-section">anderer Link</a>';
    component.actionEnabled = true;
    const selection: jest.Mock = jest.fn();
    component.actionSelected.subscribe(selection);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    element.querySelector<HTMLElement>('.info-banner-text p')?.click();
    const click: MouseEvent = new MouseEvent('click', { bubbles: true, cancelable: true });
    element.querySelector('.info-banner-text a')?.dispatchEvent(click);
    expect(click.defaultPrevented).toBe(false);
    expect(selection).not.toHaveBeenCalled();
  });

  it('given_unsafe_html_when_rendering_then_uses_angular_sanitization', (): void => {
    component.text =
      '<p onclick="alert(1)">Text <strong>bold</strong></p><script>alert(1)</script><img src="x" onerror="alert(1)">';
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.info-banner-text p')?.textContent).toBe('Text bold');
    expect(element.querySelector('.info-banner-text strong')?.textContent).toBe('bold');
    expect(element.querySelector('.info-banner-text script')).toBeNull();
    expect(element.querySelector('.info-banner-text [onclick]')).toBeNull();
    expect(element.querySelector('.info-banner-text [onerror]')).toBeNull();
  });

  it.each([
    { state: 'warning' as const, expectedIcon: 'warningHexFilled' },
    { state: 'info' as const, expectedIcon: 'checkCircleSolid' },
    { state: 'critical' as const, expectedIcon: 'exclamationCircleSolid' },
    { state: 'positive' as const, expectedIcon: 'checkCircleSolid' }
  ])(
    'given_banner($state)_when_rendering_then_uses_icon($expectedIcon)_and_matching_color',
    ({ state, expectedIcon }): void => {
      component.state = state;
      fixture.detectChanges();
      expect(component.getIcon()).toBe(expectedIcon);
      const element: HTMLElement = fixture.nativeElement;
      expect(element.classList).toContain(`info-banner-${state}`);
    }
  );
});
