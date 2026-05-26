import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { LoginRequest } from '../models/auth.models';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.scss']
})
export class LoginComponent implements OnInit {

  loginForm!: FormGroup;
  isLoading   = false;
  showPassword = false;
  errorMessage = '';
  loginSuccess = false;

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    public router: Router
  ) {}

  ngOnInit(): void {
    this.loginForm = this.fb.group({
      username: ['', [Validators.required, Validators.minLength(3)]],
      password: ['', [Validators.required]]
    });
  }

  get f() {
    return this.loginForm.controls;
  }

  get usernameError(): string {
    const ctrl = this.f['username'];
    if (ctrl.touched && ctrl.errors) {
      if (ctrl.errors['required'])    return 'Username is required';
      if (ctrl.errors['minlength'])   return 'Username must be at least 3 characters';
    }
    return '';
  }

  get passwordError(): string {
    const ctrl = this.f['password'];
    if (ctrl.touched && ctrl.errors) {
      if (ctrl.errors['required']) return 'Password is required';
    }
    return '';
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  onSubmit(): void {
    this.errorMessage = '';

    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.isLoading = true;

    const credentials: LoginRequest = {
      username: this.f['username'].value.trim(),
      password: this.f['password'].value
    };

    this.authService.login(credentials).subscribe({
      next: () => {
        this.loginSuccess = true;
        setTimeout(() => {
          this.isLoading = false;
          this.router.navigate(['/dashboard']);
        }, 800);
      },
      error: (err: { error?: { message?: string; error?: string } }) => {
        this.isLoading = false;
        this.errorMessage =
          err?.error?.message ||
          err?.error?.error  ||
          'Invalid credentials. Please try again.';
      }
    });
  }
}
