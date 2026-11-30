import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MsalService, MSAL_INSTANCE } from '@azure/msal-angular';
import { PublicClientApplication } from '@azure/msal-browser';
import { Home } from './home';

describe('Home', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideRouter([]),
        { provide: MSAL_INSTANCE, useValue: new PublicClientApplication({ auth: { clientId: 'test' } }) },
        MsalService],
    }).compileComponents();
  });
  it('should create', () => {
    expect(TestBed.createComponent(Home).componentInstance).toBeTruthy();
  });
});
