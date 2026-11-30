import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { MsalService, MSAL_INSTANCE } from '@azure/msal-angular';
import { PublicClientApplication } from '@azure/msal-browser';
import { Catalogo } from './catalogo';

describe('Catalogo', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Catalogo],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
        { provide: MSAL_INSTANCE, useValue: new PublicClientApplication({ auth: { clientId: 'test' } }) },
        MsalService],
    }).compileComponents();
  });
  it('should create', () => {
    expect(TestBed.createComponent(Catalogo).componentInstance).toBeTruthy();
  });
});
