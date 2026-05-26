import { Component, OnInit, OnDestroy, ElementRef, ViewChild } from '@angular/core';
import { RouterOutlet, RouterLink, Router, NavigationEnd, Event } from '@angular/router';
import { CommonModule } from '@angular/common';
import { filter, Subscription } from 'rxjs';

@Component({
  selector: 'app-auth-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, CommonModule],
  templateUrl: './auth-layout.component.html',
  styleUrls: ['./auth-layout.component.scss']
})
export class AuthLayoutComponent implements OnInit, OnDestroy {

  activeTab: 'login' | 'register' = 'login';
  particles: { x: number; y: number; size: number; delay: number; duration: number }[] = [];

  private routerSub!: Subscription;

  constructor(private router: Router) {}

  ngOnInit(): void {
    this.generateParticles();

    // Sync active tab with current route
    this.routerSub = this.router.events
      .pipe(filter((e: Event): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe((e: NavigationEnd) => {
        this.activeTab = e.url.includes('register') ? 'register' : 'login';
      });

    // Set initial tab from current URL
    const currentUrl = this.router.url;
    this.activeTab = currentUrl.includes('register') ? 'register' : 'login';
  }

  ngOnDestroy(): void {
    this.routerSub?.unsubscribe();
  }

  switchTab(tab: 'login' | 'register'): void {
    this.activeTab = tab;
    this.router.navigate(['/auth', tab]);
  }

  private generateParticles(): void {
    this.particles = Array.from({ length: 18 }, (_, i) => ({
      x: Math.random() * 100,
      y: Math.random() * 100,
      size: 2 + Math.random() * 4,
      delay: Math.random() * 5,
      duration: 6 + Math.random() * 6
    }));
  }
}
