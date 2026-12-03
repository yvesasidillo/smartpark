import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiResult, ApiService } from './api.service';
import { TOKEN_KEY } from './auth.interceptor';

describe('ApiService', () => {
  let api: ApiService;
  let ctrl: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(ApiService);
    ctrl = TestBed.inject(HttpTestingController);
  });

  afterEach(() => ctrl.verify());

  it('200 body', () => {
    let result!: ApiResult;
    api.get('/api/lots/LOT-A').subscribe((r) => (result = r));
    ctrl.expectOne('/api/lots/LOT-A').flush({ lotId: 'LOT-A' });
    expect(result).toEqual({
      method: 'GET',
      path: '/api/lots/LOT-A',
      status: 200,
      statusText: 'OK',
      body: { lotId: 'LOT-A' },
    });
  });

  it('409 body', () => {
    let result!: ApiResult;
    api.post('/api/parking/check-in', { lotId: 'LOT-C' }).subscribe((r) => (result = r));
    ctrl
      .expectOne('/api/parking/check-in')
      .flush({ status: 409, message: 'Parking lot LOT-C is full' }, { status: 409, statusText: 'Conflict' });
    expect(result.status).toBe(409);
    expect(result.statusText).toBe('Conflict');
    expect((result.body as { message: string }).message).toBe('Parking lot LOT-C is full');
  });

  it('network error', () => {
    let result!: ApiResult;
    let completed = false;
    api.get('/api/lots/X').subscribe({ next: (r) => (result = r), complete: () => (completed = true) });
    ctrl.expectOne('/api/lots/X').error(new ProgressEvent('error'));
    expect(result.status).toBe(0);
    expect(completed).toBe(true);
  });

  it('login stores token', () => {
    api.login('u', 'p').subscribe();
    const req = ctrl.expectOne('/api/auth/login');
    expect(req.request.body).toEqual({ username: 'u', password: 'p' });
    req.flush({ token: 't1', tokenType: 'Bearer', expiresIn: 3600 });
    expect(sessionStorage.getItem(TOKEN_KEY)).toBe('t1');
  });

  it('encodes path value', () => {
    expect(api.seg(' A/B ')).toBe('A%2FB');
  });
});
