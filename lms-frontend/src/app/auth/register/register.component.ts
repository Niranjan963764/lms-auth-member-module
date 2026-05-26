import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators, AbstractControl } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { RegisterRequest } from '../models/auth.models';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.scss']
})
export class RegisterComponent implements OnInit {

  registerForm!: FormGroup;
  isLoading      = false;
  showPassword   = false;
  errorMessage   = '';
  successMessage = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    public router: Router
  ) {}

  ngOnInit(): void {
    this.registerForm = this.fb.group({
      username:  ['', [Validators.required, Validators.minLength(3), Validators.maxLength(30)]],
      password:  ['', [Validators.required, Validators.minLength(8)]],
      fullName:  ['', [Validators.required, Validators.minLength(2)]],
      phone:     ['', [Validators.required, Validators.pattern('^[0-9]{10,15}$')]],
      email:     ['', [Validators.required, Validators.email]],
      address:   ['', [Validators.required, Validators.minLength(5)]]
    });
  }

  get f() {
    return this.registerForm.controls;
  }

  fieldError(field: string): string {
    const ctrl = this.f[field];
    if (!ctrl || !ctrl.touched || !ctrl.errors) return '';

    switch (field) {
      case 'username':
        if (ctrl.errors['required'])   return 'Username is required';
        if (ctrl.errors['minlength'])  return 'Username must be at least 3 characters';
        if (ctrl.errors['maxlength'])  return 'Username cannot exceed 30 characters';
        break;
      case 'password':
        if (ctrl.errors['required'])   return 'Password is required';
        if (ctrl.errors['minlength'])  return 'Password must contain minimum 8 characters';
        break;
      case 'fullName':
        if (ctrl.errors['required'])   return 'Full name is required';
        if (ctrl.errors['minlength'])  return 'Full name must be at least 2 characters';
        break;
      case 'phone':
        if (ctrl.errors['required'])   return 'Phone number is required';
        if (ctrl.errors['pattern'])    return 'Phone must be a valid number (10-15 digits)';
        break;
      case 'email':
        if (ctrl.errors['required'])   return 'Email is required';
        if (ctrl.errors['email'])      return 'Invalid email format';
        break;
      case 'address':
        if (ctrl.errors['required'])   return 'Address is required';
        if (ctrl.errors['minlength'])  return 'Address must be at least 5 characters';
        break;
    }
    return '';
  }

  hasError(field: string): boolean {
    const ctrl = this.f[field];
    return !!(ctrl?.touched && ctrl?.errors);
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  onSubmit(): void {
    this.errorMessage   = '';
    this.successMessage = '';

    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }

    this.isLoading = true;

    const payload: RegisterRequest = {
      username: this.f['username'].value.trim(),
      password: this.f['password'].value,
      name:     this.f['fullName'].value.trim(),
      phone:    this.f['phone'].value.trim(),
      email:    this.f['email'].value.trim().toLowerCase(),
      address:  this.f['address'].value.trim()
    };

    this.authService.register(payload).subscribe({
      next: () => {
        this.isLoading      = false;
        this.successMessage = 'Registration successful! Redirecting to login...';
        setTimeout(() => {
          this.router.navigate(['/auth/login']);
        }, 1500);
      },
      error: (err: { error?: { message?: string; error?: string } }) => {
        this.isLoading     = false;
        this.errorMessage  =
          err?.error?.message ||
          err?.error?.error  ||
          'Registration failed. Please try again.';
      }
    });
  }
}
