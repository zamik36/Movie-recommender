import { Bookmark, Heart, Info, Play, Star } from 'lucide-react';
import { Link } from 'react-router-dom';
import type { Movie } from '../types/domain';
import { formatGenre, formatPercent, formatRating, yearLabel } from '../utils/locale';

type HeroProps = {
  movie?: Movie & { score?: number };
  liked?: boolean;
  watchlisted?: boolean;
  onToggleLike?: (movie: Movie) => Promise<void>;
  onToggleWatchlist?: (movie: Movie) => Promise<void>;
};

export function Hero({ movie, liked = false, watchlisted = false, onToggleLike, onToggleWatchlist }: HeroProps) {
  const match = movie?.matchScore ?? (movie?.score ? Math.round(movie.score * 100) : 97);
  const rating = formatRating(movie?.externalRating);

  return (
    <section className="heroPanel">
      {movie?.posterUrl && <img className="heroBackdrop" src={movie.posterUrl} alt="" aria-hidden="true" />}
      <div className="heroShade" />
      <div className="heroContent">
        <span className="topMatch">
          <Star size={15} fill="currentColor" />
          Лучший матч
        </span>
        <h1>{movie?.title ?? 'Найдите следующий любимый фильм'}</h1>
        <div className="heroMeta">
          <span>{yearLabel(movie?.releaseYear)}</span>
          {movie?.genres.slice(0, 3).map((genre) => <span key={genre}>{formatGenre(genre)}</span>)}
          {rating && (
            <span className="ratingText">
              <Star size={14} fill="currentColor" />
              {rating}
            </span>
          )}
        </div>
        <p>{movie?.description || 'Персональные подборки, удобный поиск, список к просмотру и история вкуса в одном кинематографичном интерфейсе.'}</p>
        <div className="heroActions">
          {movie && (
            <Link className="primaryAction" to={`/movies/${movie.movieId}`}>
              <Play size={18} fill="currentColor" />
              Смотреть
            </Link>
          )}
          {movie && (
            <>
              <button className="circleButton" type="button" title="Нравится" onClick={() => onToggleLike?.(movie)}>
                <Heart size={19} fill={liked ? 'currentColor' : 'none'} />
              </button>
              <button className="circleButton" type="button" title="В список" onClick={() => onToggleWatchlist?.(movie)}>
                <Bookmark size={19} fill={watchlisted ? 'currentColor' : 'none'} />
              </button>
            </>
          )}
          {movie && (
            <Link className="circleButton" to={`/movies/${movie.movieId}`} title="Подробнее">
              <Info size={19} />
            </Link>
          )}
        </div>
      </div>
      <div className="matchCircle">
        <strong>{formatPercent(match)}</strong>
        <span>Match</span>
      </div>
    </section>
  );
}
