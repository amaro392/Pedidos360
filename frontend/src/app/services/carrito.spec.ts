import { TestBed } from '@angular/core/testing';
import { CarritoService } from './carrito';

describe('CarritoService', () => {
  let service: CarritoService;
  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(CarritoService);
  });
  it('should be created', () => { expect(service).toBeTruthy(); });
  it('should add a product to the cart', () => {
    service.agregar({ id: 1, nombre: 'Test', precio: 100 });
    expect(service.getItems().length).toBe(1);
  });
});
