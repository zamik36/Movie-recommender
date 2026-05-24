import type {
  AuthResponse,
  CollectionCategory,
  ExternalMovieSearchResponse,
  ModelInfo,
  Movie,
  RecommendationFilters,
  RecommendationResponse,
  User,
  UserProfile,
} from '../types/domain';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';
const TOKEN_KEY = 'cinemind_token';

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function storeToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token);
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(options?.headers);
  headers.set('Content-Type', 'application/json');
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    const body = await response.text();
    throw new Error(readError(body, response.status));
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

function readError(body: string, status: number) {
  if (!body) return `Запрос завершился ошибкой: ${status}`;
  try {
    const parsed = JSON.parse(body) as { error?: string };
    return parsed.error ?? body;
  } catch {
    return body;
  }
}

export const api = {
  login: (usernameOrEmail: string, password: string) =>
    request<AuthResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ usernameOrEmail, password }),
    }),
  register: (username: string, email: string, password: string) =>
    request<AuthResponse>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({ username, email, password }),
    }),
  me: () => request<User>('/api/auth/me'),
  movies: (filters?: {
    query?: string;
    genre?: string;
    country?: string;
    yearFrom?: string;
    yearTo?: string;
    minLength?: string;
    maxLength?: string;
    minRating?: string;
    userId?: number;
  }) => request<Movie[]>(`/api/movies${filters ? `?${new URLSearchParams(Object.entries(filters)
    .filter(([, value]) => value !== undefined && value !== '')
    .map(([key, value]) => [key, String(value)]))}` : ''}`),
  movie: (movieId: number) => request<Movie>(`/api/movies/${movieId}`),
  search: (query: string) => request<Movie[]>(`/api/movies/search?query=${encodeURIComponent(query)}`),
  genre: (genre: string) => request<Movie[]>(`/api/movies/genre/${encodeURIComponent(genre)}`),
  history: (userId: number) => request<Movie[]>(`/api/users/${userId}/history`),
  profile: (userId: number) => request<UserProfile>(`/api/users/${userId}/profile`),
  likes: (userId: number) => request<Movie[]>(`/api/users/${userId}/likes`),
  addLike: (userId: number, movieId: number) =>
    request<Movie>(`/api/users/${userId}/likes/${movieId}`, { method: 'POST' }),
  removeLike: (userId: number, movieId: number) =>
    request<void>(`/api/users/${userId}/likes/${movieId}`, { method: 'DELETE' }),
  watchlist: (userId: number) => request<Movie[]>(`/api/users/${userId}/watchlist`),
  addToWatchlist: (userId: number, movieId: number) =>
    request<Movie>(`/api/users/${userId}/watchlist/${movieId}`, { method: 'POST' }),
  removeFromWatchlist: (userId: number, movieId: number) =>
    request<void>(`/api/users/${userId}/watchlist/${movieId}`, { method: 'DELETE' }),
  watchHistory: (userId: number) => request<Movie[]>(`/api/users/${userId}/watch-history`),
  recordWatch: (userId: number, movieId: number) =>
    request<Movie>(`/api/users/${userId}/watch-history/${movieId}`, { method: 'POST' }),
  recommendations: (userId: number, topK = 10, filters: RecommendationFilters = {}) =>
    request<RecommendationResponse>('/api/recommendations', {
      method: 'POST',
      body: JSON.stringify({ userId, topK, ...filters }),
    }),
  rate: (userId: number, movieId: number, rating: number) =>
    request('/api/ratings', {
      method: 'POST',
      body: JSON.stringify({ userId, movieId, rating }),
    }),
  modelInfo: () => request<ModelInfo>('/api/model/metadata'),
  externalSearch: (query: string, userId?: number, page = 1) =>
    request<ExternalMovieSearchResponse>(
      `/api/external/movies/search?query=${encodeURIComponent(query)}&page=${page}${userId ? `&userId=${userId}` : ''}`,
    ),
  importExternalMovie: (externalMovieId: number, userId?: number) =>
    request<Movie>(`/api/external/movies/${externalMovieId}/import${userId ? `?userId=${userId}` : ''}`, {
      method: 'POST',
    }),
  externalMatch: (externalMovieId: number, userId?: number) =>
    request<{ matchScore: number; matchReasons: string[] }>(
      `/api/external/movies/${externalMovieId}/match${userId ? `?userId=${userId}` : ''}`,
    ),
  collectionCategories: () => request<CollectionCategory[]>('/api/collections/categories'),
};
