export type User = {
  id: number;
  username: string;
  email: string;
  createdAt: string;
};

export type MovieSource = 'MOVIELENS' | 'TMDB' | 'POISK_KINO';

export type Movie = {
  id?: number;
  movieId: number;
  source: MovieSource;
  sourceMovieId: number;
  title: string;
  genres: string[];
  posterUrl?: string;
  description?: string;
  releaseYear?: number;
  externalRating?: number | null;
  countries: string[];
  movieLength?: number | null;
  ageRating?: number | null;
  type?: string | null;
  votes?: number | null;
  alternativeTitle?: string | null;
  matchScore?: number | null;
  matchReasons?: string[];
};

export type ExternalMovie = {
  externalMovieId: number;
  importedMovieId?: number | null;
  title: string;
  genres: string[];
  posterUrl?: string;
  description?: string;
  releaseYear?: number;
  externalRating?: number | null;
  countries: string[];
  movieLength?: number | null;
  ageRating?: number | null;
  type?: string | null;
  popularity?: number;
  matchScore?: number | null;
  matchReasons: string[];
};

export type ExternalMovieSearchResponse = {
  page: number;
  totalPages: number;
  results: ExternalMovie[];
};

export type RecommendationItem = Movie & {
  score: number;
};

export type WeightedPreference = {
  value: string;
  weight: number;
};

export type TasteProfile = {
  genres: WeightedPreference[];
  countries: WeightedPreference[];
  yearFrom?: number | null;
  yearTo?: number | null;
  movieLengthFrom?: number | null;
  movieLengthTo?: number | null;
  minimumRating?: number | null;
  type?: string | null;
  reasons: string[];
};

export type RecommendationResponse = {
  userId: number;
  strategy: string;
  tasteProfile: TasteProfile;
  recommendations: RecommendationItem[];
};

export type ModelInfo = {
  metadata: Record<string, unknown>;
  evaluation: Record<string, unknown>;
  onnxValidation?: Record<string, unknown> | null;
  runtime?: Record<string, unknown>;
  poiskKino?: Record<string, unknown>;
};

export type RecommendationFilters = {
  genre?: string;
  country?: string;
  yearFrom?: number;
  yearTo?: number;
  movieLengthFrom?: number;
  movieLengthTo?: number;
  minimumRating?: number;
  type?: string;
};

export type AuthResponse = {
  token: string;
  user: User;
};

export type GenrePreference = {
  genre: string;
  count: number;
  share: number;
};

export type UserProfile = {
  user: User;
  watchedCount: number;
  ratedCount: number;
  likedCount: number;
  watchlistCount: number;
  tasteProfile: GenrePreference[];
  recentHistory: Movie[];
};

export type CollectionCategory = {
  id: string;
  title: string;
  subtitle: string;
  genre: string;
  movies: Movie[];
};
