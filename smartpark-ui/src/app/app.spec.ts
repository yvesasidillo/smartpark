import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient()],
    }).compileComponents();
  });

  it('renders', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('h1')?.textContent).toContain('SmartPark tester');
  });

  it('find buttons disabled when blank', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    const lot = el.querySelectorAll<HTMLButtonElement>('#lot-find button');
    const veh = el.querySelectorAll<HTMLButtonElement>('#vehicle-find button');
    expect(lot.length).toBe(3);
    expect(veh.length).toBe(1);
    expect([...lot, ...veh].every((b) => b.disabled)).toBe(true);

    for (const [sel, value] of [['#lot-find input', 'LOT-A'], ['#vehicle-find input', 'ABC-1234']]) {
      const input = el.querySelector<HTMLInputElement>(sel)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    expect([...lot, ...veh].every((b) => !b.disabled)).toBe(true);
  });

  it('status 0 shows friendly text', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    fixture.componentInstance.last.set({
      method: 'GET', path: '/api/lots/LOT-A', status: 0, statusText: 'Unknown Error', body: new Event('error'),
    });
    fixture.detectChanges();
    const text = (fixture.nativeElement as HTMLElement).querySelector('.result')?.textContent ?? '';
    expect(text).toContain('No response — is the API running on port 8080?');
    expect(text).toContain('GET /api/lots/LOT-A');
    expect(text).not.toContain('{}');
  });
});
