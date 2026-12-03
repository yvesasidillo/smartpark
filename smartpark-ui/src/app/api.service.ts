import { HttpClient, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { catchError, map, Observable, of, tap } from 'rxjs';
import { TOKEN_KEY } from './auth.interceptor';

export interface ApiResult {
  method: string;
  path: string;
  status: number;
  statusText: string;
  body: unknown;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  get(path: string): Observable<ApiResult> {
    return this.call('GET', path, this.http.get(path, { observe: 'response' }));
  }

  post(path: string, body: unknown): Observable<ApiResult> {
    return this.call('POST', path, this.http.post(path, body, { observe: 'response' }));
  }

  login(username: string, password: string): Observable<ApiResult> {
    return this.post('/api/auth/login', { username, password }).pipe(
      tap((r) => {
        const token = (r.body as { token?: string } | null)?.token;
        if (r.status === 200 && token) {
          sessionStorage.setItem(TOKEN_KEY, token);
        }
      }),
    );
  }

  seg(value: string): string {
    return encodeURIComponent(value.trim());
  }

  private call(method: string, path: string, req: Observable<HttpResponse<unknown>>): Observable<ApiResult> {
    return req.pipe(
      map((res) => ({ method, path, status: res.status, statusText: res.statusText, body: res.body })),
      catchError((err: HttpErrorResponse) =>
        of({ method, path, status: err.status, statusText: err.statusText, body: err.error }),
      ),
    );
  }
}
