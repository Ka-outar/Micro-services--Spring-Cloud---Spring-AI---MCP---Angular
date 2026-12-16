import {Injectable, signal} from '@angular/core';

@Injectable({providedIn : "root"})
export class LoadingService {
  private loading = signal(false);
  isLoading = this.loading.asReadonly();
  setLoading(value: boolean) {
    this.loading.set(value);
  }
}
