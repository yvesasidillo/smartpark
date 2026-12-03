import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { authInterceptor, TOKEN_KEY } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let ctrl: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    ctrl = TestBed.inject(HttpTestingController);
  });

  afterEach(() => ctrl.verify());

  it('adds bearer header when token stored', () => {
    sessionStorage.setItem(TOKEN_KEY, 'abc');
    http.get('/api/lots/X').subscribe();
    const req = ctrl.expectOne('/api/lots/X');
    expect(req.request.headers.get('Authorization')).toBe('Bearer abc');
    req.flush({});
  });

  it('no token, no header', () => {
    http.get('/api/lots/X').subscribe();
    const req = ctrl.expectOne('/api/lots/X');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('skips login', () => {
    sessionStorage.setItem(TOKEN_KEY, 'abc');
    http.post('/api/auth/login', {}).subscribe();
    const req = ctrl.expectOne('/api/auth/login');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });
});
