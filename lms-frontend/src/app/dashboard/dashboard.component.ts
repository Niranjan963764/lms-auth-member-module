import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../auth/services/auth.service';
import { TokenStorageService } from '../core/services/token-storage.service';
import { UserInfo } from '../auth/models/auth.models';

interface SummaryCard {
  icon: string;
  label: string;
  value: string;
  trend: string;
  trendUp: boolean;
  color: string;
}

interface NavItem {
  icon: string;
  label: string;
  route: string;
  active?: boolean;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.scss']
})
export class DashboardComponent implements OnInit {

  currentUser: UserInfo | null = null;
  isSidebarOpen = true;
  currentTime = new Date();

  summaryCards: SummaryCard[] = [
    { icon: 'menu_book',    label: 'Total Books',       value: '12,450', trend: '+2.4%',  trendUp: true,  color: '#1E5EFF' },
    { icon: 'people',       label: 'Active Members',    value: '3,218',  trend: '+8.1%',  trendUp: true,  color: '#28C76F' },
    { icon: 'swap_horiz',   label: 'Circulations Today',value: '147',    trend: '-3.2%',  trendUp: false, color: '#FF9F43' },
    { icon: 'account_balance_wallet', label: 'Pending Fines', value: '₹8,920', trend: '+1.5%', trendUp: false, color: '#FF5A5F' }
  ];

  navItems: NavItem[] = [
    { icon: 'dashboard',    label: 'Dashboard',         route: '/dashboard',          active: true },
    { icon: 'menu_book',    label: 'Book Catalog',      route: '/catalog'                          },
    { icon: 'people',       label: 'Members',           route: '/members'                          },
    { icon: 'swap_horiz',   label: 'Circulation',       route: '/circulation'                      },
    { icon: 'assignment_return', label: 'Returns',      route: '/returns'                          },
    { icon: 'receipt_long', label: 'Fines',             route: '/fines'                            },
    { icon: 'analytics',    label: 'Reports',           route: '/reports'                          },
    { icon: 'settings',     label: 'Settings',          route: '/settings'                         }
  ];

  recentBorrows = [
    { member: 'Arun Kumar',    book: 'Clean Code',             due: '2026-06-02', status: 'ACTIVE'   },
    { member: 'Priya Sharma',  book: 'Design Patterns',        due: '2026-05-28', status: 'OVERDUE'  },
    { member: 'Raj Patel',     book: 'The Pragmatic Programmer',due: '2026-06-10', status: 'ACTIVE'  },
    { member: 'Meena Nair',    book: 'Domain-Driven Design',   due: '2026-05-20', status: 'RETURNED' },
    { member: 'Karthik Rao',   book: 'Refactoring',            due: '2026-06-05', status: 'ACTIVE'   }
  ];

  constructor(
    private authService: AuthService,
    private tokenStorage: TokenStorageService
  ) {}

  ngOnInit(): void {
    this.currentUser = this.tokenStorage.getUser();
    setInterval(() => this.currentTime = new Date(), 60000);
  }

  getGreeting(): string {
    const hour = this.currentTime.getHours();
    if (hour < 12) return 'Morning';
    if (hour < 17) return 'Afternoon';
    return 'Evening';
  }

  logout(): void {
    this.authService.logout();
  }

  toggleSidebar(): void {
    this.isSidebarOpen = !this.isSidebarOpen;
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'ACTIVE':   return 'status--active';
      case 'OVERDUE':  return 'status--overdue';
      case 'RETURNED': return 'status--returned';
      default:         return '';
    }
  }
}
