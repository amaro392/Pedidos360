import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ProductoService } from './producto';
import { environment } from '../../environments/environment';

describe('ProductoService', () => {
  let service: ProductoService;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ProductoService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  it('should list products', () => {
    service.listar().subscribe((d) => expect(d.length).toBe(1));
    const req = http.expectOne(environment.apiBaseUrl + '/productos');
    req.flush([{ id: 1, nombre: 'T', precio: 1, stock: 1, categoria: 'x' }]);
  });
});
