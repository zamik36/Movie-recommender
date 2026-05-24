import { BadgeCheck, Bookmark, Heart, Star } from 'lucide-react';
import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import type { Movie } from '../types/domain';
import { formatGenre, formatPercent, formatRating, yearLabel } from '../utils/locale';
import { MoviePoster } from './MoviePoster';

type MovieCardProps = {
  movie: Movie & { score?: number };
  onRate?: (movie: Movie, rating: number) => Promise<void>;
  liked?: boolean;
  watchlisted?: boolean;
  onToggleLike?: (movie: Movie) => Promise<void>;
  onToggleWatchlist?: (movie: Movie) => Promise<void>;
  showScore?: boolean;
};

export function MovieCard({
  movie,
  onRate,
  liked = false,
  watchlisted = false,
  onToggleLike,
  onToggleWatchlist,
  showScore = false,
}: MovieCardProps) {
  const rating = formatRating(movie.externalRating);

  return (
    <article className="movieCard">
      <div className="movieCardActions">
        <IconToggle
          label={liked ? 'Убрать лайк' : 'Нравится'}
          active={liked}
          onClick={() => onToggleLike?.(movie)}
        >
          <Heart size={16} fill={liked ? 'currentColor' : 'none'} />
        </IconToggle>
        <IconToggle
          label={watchlisted ? 'Убрать из списка' : 'В список'}
          active={watchlisted}
          onClick={() => onToggleWatchlist?.(movie)}
        >
          <Bookmark size={16} fill={watchlisted ? 'currentColor' : 'none'} />
        </IconToggle>
      </div>

      <Link to={`/movies/${movie.movieId}`} className="movieCardLink">
        <MoviePoster movieId={movie.movieId} title={movie.title} posterUrl={movie.posterUrl} />
        <div className="movieCardBody">
          <div>
            <h3>{movie.title}</h3>
            <p>{yearLabel(movie.releaseYear)}</p>
          </div>
          <div className="movieMeta">
            {rating && (
              <span className="ratingText">
                <Star size={14} fill="currentColor" />
                {rating}
              </span>
            )}
          </div>
          <div className="miniChips">
            {movie.genres.slice(0, 2).map((genre) => (
              <span key={genre}>{formatGenre(genre)}</span>
            ))}
          </div>
          {movie.matchScore != null && <MatchBadge value={movie.matchScore} />}
          {showScore && <ScoreMeter score={Number(movie.score ?? 0)} />}
        </div>
      </Link>

      {onRate && (
        <div className="ratingBar">
          {[3, 4, 5].map((rating) => (
            <button key={rating} onClick={() => onRate(movie, rating)} type="button">
              <Star size={14} />
              {rating}
            </button>
          ))}
        </div>
      )}
    </article>
  );
}

function IconToggle({
  label,
  active,
  onClick,
  children,
}: {
  label: string;
  active: boolean;
  onClick: () => void;
  children: ReactNode;
}) {
  return (
    <button
      className={`roundIcon ${active ? 'activeIcon' : ''}`}
      type="button"
      title={label}
      aria-label={label}
      onClick={onClick}
    >
      {children}
    </button>
  );
}

function MatchBadge({ value }: { value: number }) {
  return (
    <div className="matchBadge">
      <BadgeCheck size={15} />
      {formatPercent(value)}
    </div>
  );
}

function ScoreMeter({ score }: { score: number }) {
  const normalized = Math.max(8, Math.min(100, score * 100));
  return (
    <div className="scoreMeter">
      <span style={{ width: `${normalized}%` }} />
      <strong>{score.toFixed(3)}</strong>
    </div>
  );
}
