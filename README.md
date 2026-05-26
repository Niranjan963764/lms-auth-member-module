# LMS Implementation Walkthrough

## ✅ Build Verification

**Angular 17 frontend compiles successfully with 0 errors:**
```
Application bundle generation complete. [4.487 seconds]
Initial chunk: 1.44 MB | Lazy chunks: dashboard, register, login, auth-layout
```

---

## Part 1 — Angular 17 Authentication Module

### 📁 Files Created

```
src/
├── index.html                              → Google Fonts (Inter, Manrope), Material Icons, SEO
├── styles.scss                             → Full design system: CSS vars, animations, resets
├── main.ts                                 → Fixed strict-mode entry point
├── environments/
│   ├── environment.ts                      → apiUrl: http://localhost:8080/api
│   └── environment.production.ts          → apiUrl: /api (relative, for reverse proxy)
└── app/
    ├── app.component.ts                    → Minimal shell (<router-outlet>)
    ├── app.config.ts                       → HttpClient + authInterceptor + Animations
    ├── app.routes.ts                       → Lazy routes: /auth → AuthLayout, /dashboard
    ├── core/
    │   ├── interceptors/auth.interceptor.ts → Functional interceptor, auto-attaches JWT
    │   ├── guards/auth.guard.ts             → Functional guard, redirects to /auth/login
    │   └── services/token-storage.service.ts → JWT store/decode/expiry check
    ├── auth/
    │   ├── auth.routes.ts                  → /login, /register lazy routes
    │   ├── models/auth.models.ts           → LoginRequest, RegisterRequest, AuthResponse types
    │   ├── services/auth.service.ts        → POST /api/auth/login, /register
    │   ├── login/
    │   │   ├── login.component.ts          → Reactive form, loading state, JWT storage
    │   │   ├── login.component.html        → Username + password + eye toggle + forgot
    │   │   └── login.component.scss        → Imports shared auth-form partial
    │   └── register/
    │       ├── register.component.ts       → 6-field reactive form, real-time validation
    │       ├── register.component.html     → All 6 fields with icons, inline errors
    │       └── register.component.scss     → Imports shared auth-form partial
    ├── shared/
    │   └── styles/_auth-form.scss          → Shared: inputs, labels, button, error messages
    ├── layout/
    │   └── auth-layout/
    │       ├── auth-layout.component.ts    → Split-panel shell, particle gen, tab sync
    │       ├── auth-layout.component.html  → 60% hero + 40% card with tab switcher
    │       └── auth-layout.component.scss  → Hero panel, particles, geo shapes, glassmorphism
    └── dashboard/
        ├── dashboard.component.ts          → Sidebar data, summary cards, greeting logic
        ├── dashboard.component.html        → Collapsible sidebar + topbar + cards + table
        └── dashboard.component.scss        → Enterprise dark theme, status badges, responsive
```

### 🎨 Design Implemented

| Feature | Implementation |
|---------|----------------|
| **Split Panel** | 60% hero / 40% auth card — CSS Flexbox |
| **Hero Background** | Multi-stop navy gradient + radial glows |
| **Animated Particles** | 18 random particles, `particle-drift` keyframe |
| **Geometric Shapes** | 4 floating CSS shapes with `float` keyframe |
| **Book Illustration** | Custom inline SVG with open book + bookmark + sparkles |
| **Glassmorphism Card** | `backdrop-filter: blur`, translucent bg, blue border |
| **Tab Switcher** | Glowing underline indicator, route-synced |
| **Input Focus Glow** | `box-shadow: 0 0 0 3px rgba(30,94,255,0.45)` |
| **Button Hover** | `translateY(-2px)` + stronger glow shadow |
| **Error Messages** | Slide-in with icon, red border on field |
| **Responsive** | Desktop 60/40, Tablet 55/45, Mobile stacked |

### 🔌 How to Run

```bash
cd C:\Users\nvbal\.gemini\antigravity\scratch\lms-frontend
npm run start
# Opens at http://localhost:4200
# → Redirects to /auth/login automatically
```

### 🔗 API Integration

Update `src/environments/environment.ts` if your API Gateway runs on a different port:
```typescript
export const environment = {
  apiUrl: 'http://localhost:8080/api'  // ← change this
};
```

The auth service calls:
- `POST http://localhost:8080/api/auth/login`
- `POST http://localhost:8080/api/auth/register`

Expected login response:
```json
{ "accessToken": "eyJhbGci...", "refreshToken": "...", "role": "MEMBER" }
```

---

## Part 2 — Spring Boot `lms-member-service` APIs

### 📁 Files Created

```
src/main/java/com/lms/
├── entity/BorrowedBook.java              → JPA entity with lifecycle hooks + BorrowStatus enum
├── repository/BorrowedBookRepository.java → 6 JPQL queries + Pageable support
├── dto/
│   ├── BorrowedBookDTO.java              → Response DTO with renewalAllowed + overdueDays
│   ├── RenewRequestDTO.java              → { bookId, memberId }
│   ├── ReturnRequestDTO.java             → { bookId, memberId }
│   └── ApiResponseDTO.java              → Generic envelope with factory methods
├── service/
│   ├── BorrowedBookService.java          → Interface contract
│   └── impl/BorrowedBookServiceImpl.java → Business logic + fine calculation
├── controller/BorrowedBookController.java → 4 REST endpoints
├── exception/
│   ├── BookNotFoundException.java        → 404 with convenience constructor
│   ├── RenewalNotAllowedException.java   → 422 business rule violation
│   └── GlobalExceptionHandler.java       → Covers 6 exception types
└── util/FineCalculator.java              → Fine rate: ₹5/day, max renewals: 2, +7 days

src/test/java/com/lms/
├── controller/BorrowedBookControllerTest.java  → 9 MockMvc tests
└── service/impl/BorrowedBookServiceImplTest.java → 10 Mockito unit tests
```

### 📡 API Endpoints

| Method | URL | Description |
|--------|-----|-------------|
| GET | `/api/members/books?memberId=101&page=0&size=10` | Current borrows (ACTIVE+OVERDUE), paginated |
| GET | `/api/members/books/filter?memberId=101&status=OVERDUE` | Filter by ACTIVE/OVERDUE/RETURNED |
| POST | `/api/members/books/renew` | `{ bookId, memberId }` → extend due date +7 days |
| PUT | `/api/members/books/return` | `{ bookId, memberId }` → mark returned + calculate fine |

### ⚙️ Business Rules

| Rule | Implementation |
|------|---------------|
| Max renewals | 2 per borrow record (`FineCalculator.MAX_RENEWALS`) |
| Renewal extension | +7 days (`FineCalculator.RENEWAL_EXTENSION_DAYS`) |
| Fine rate | ₹5 per overdue day (`FineCalculator.FINE_RATE_PER_DAY`) |
| Cannot renew OVERDUE | `RenewalNotAllowedException` → HTTP 422 |
| Cannot renew RETURNED | `RenewalNotAllowedException` → HTTP 422 |
| Return calculates fine | `FineCalculator.calculateFine(dueDate, today)` |

### 📦 Maven Dependencies Required

Add to `pom.xml` of `lms-member-service`:

```xml
<!-- Lombok -->
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <optional>true</optional>
</dependency>

<!-- Spring Data JPA -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>

<!-- Spring Validation -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>

<!-- Test -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
```

### 🧪 Running Tests

```bash
cd lms-member-service
mvn test -Dtest="BorrowedBookControllerTest,BorrowedBookServiceImplTest"
```

---

## What Was Fixed During Build

| Issue | Fix Applied |
|-------|------------|
| `Cannot find module 'esbuild'` | `npm install esbuild --save-dev` |
| Corrupted Angular `.mjs` files | Removed and reinstalled Angular packages |
| `rxjs` types missing | Reinstalled `rxjs@7.8.1` with `--save` |
| `rxjs` not resolving in TS | Added `baseUrl` + `paths` to `tsconfig.json` |
| Implicit `any` (strict mode) | Typed all error callbacks and filter predicates |
| SCSS partial import path | Corrected relative paths from `auth/login/` depth |
| Template `includes` pipe | Replaced with `getGreeting()` component method |
| Optional chain warning | Used non-null assertion inside `*ngIf` guard |

---

## Next Steps

1. **Connect to backend**: Start `lms-iam-service` and update API URL in `environment.ts`
2. **JWT response mapping**: If your IAM service returns a different field name than `accessToken`, update `AuthService`
3. **Route protection**: Add more routes to dashboard using the existing `authGuard`
4. **lms-member-service**: Drop the generated Java files into your Maven project's package structure
5. **API Gateway routing**: Ensure `/api/members/**` routes to `lms-member-service` in your Gateway config
