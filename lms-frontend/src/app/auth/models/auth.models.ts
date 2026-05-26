export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  password: string;
  name: string;
  phone: string;
  email: string;
  address: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken?: string;
  tokenType?: string;
  role?: string;
  username?: string;
  message?: string;
}

export interface ApiError {
  status: number;
  message: string;
  errors?: string[];
  timestamp?: string;
}

export interface UserInfo {
  username: string;
  role: string;
  exp?: number;
}
