import type { Movie } from '../types/domain';
import { MovieCard } from './MovieCard';

type MovieCollectionProps = {
  movies: (Movie & { score?: number })[];
  onRate?: (movie: Movie, rating: number) => Promise<void>;
  likedIds?: Set<number>;
  watchlistIds?: Set<number>;
  onToggleLike?: (movie: Movie) => Promise<void>;
  onToggleWatchlist?: (movie: Movie) => Promise<void>;
  showScore?: boolean;
  emptyText?: string;
};

export function MovieGrid({
  movies,
  onRate,
  likedIds = new Set(),
  watchlistIds = new Set(),
  onToggleLike,
  onToggleWatchlist,
  showScore = false,
  emptyText = 'Нет фильмов для показа',
}: MovieCollectionProps) {
  if (movies.length === 0) {
    return <div className="emptyState">{emptyText}</div>;
  }

  return (
    <div className="movieGrid">
      {movies.map((movie, index) => (
        <MovieCard
          key={`${movie.movieId}-${index}`}
          movie={movie}
          onRate={onRate}
          liked={likedIds.has(movie.movieId)}
          watchlisted={watchlistIds.has(movie.movieId)}
          onToggleLike={onToggleLike}
          onToggleWatchlist={onToggleWatchlist}
          showScore={showScore}
        />
      ))}
    </div>
  );
}

export function MovieShelf(props: MovieCollectionProps) {
  if (props.movies.length === 0) {
    return <div className="emptyState">{props.emptyText ?? 'Нет фильмов для показа'}</div>;
  }

  return (
    <div className="movieShelf">
      {props.movies.map((movie, index) => (
        <MovieCard
          key={`${movie.movieId}-${index}`}
          movie={movie}
          onRate={props.onRate}
          liked={props.likedIds?.has(movie.movieId)}
          watchlisted={props.watchlistIds?.has(movie.movieId)}
          onToggleLike={props.onToggleLike}
          onToggleWatchlist={props.onToggleWatchlist}
          showScore={props.showScore}
        />
      ))}
    </div>
  );
}
