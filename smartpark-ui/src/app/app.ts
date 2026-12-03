import { JsonPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { ApiResult, ApiService } from './api.service';
import { TOKEN_KEY } from './auth.interceptor';

@Component({
  selector: 'app-root',
  imports: [FormsModule, JsonPipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private api = inject(ApiService);

  readonly last = signal<ApiResult | null>(null);
  readonly loggedIn = signal(!!sessionStorage.getItem(TOKEN_KEY));

  username = 'admin';
  password = 'admin123';
  lot = { lotId: '', location: '', capacity: 1, costPerMinute: 0.1 };
  lotFind = '';
  vehicle = { licensePlate: '', type: 'CAR', ownerName: '' };
  plateFind = '';
  checkIn = { licensePlate: '', lotId: '' };
  checkOutPlate = '';

  login() {
    this.api.login(this.username, this.password).subscribe((r) => {
      this.loggedIn.set(r.status === 200);
      this.last.set(r);
    });
  }

  createLot() { this.run(this.api.post('/api/lots', this.lot)); }
  getLot(suffix = '') { this.run(this.api.get(`/api/lots/${this.api.seg(this.lotFind)}${suffix}`)); }
  registerVehicle() { this.run(this.api.post('/api/vehicles', this.vehicle)); }
  getVehicle() { this.run(this.api.get(`/api/vehicles/${this.api.seg(this.plateFind)}`)); }
  doCheckIn() { this.run(this.api.post('/api/parking/check-in', this.checkIn)); }
  doCheckOut() { this.run(this.api.post('/api/parking/check-out', { licensePlate: this.checkOutPlate })); }

  private run(call: Observable<ApiResult>) {
    call.subscribe((r) => this.last.set(r));
  }
}
