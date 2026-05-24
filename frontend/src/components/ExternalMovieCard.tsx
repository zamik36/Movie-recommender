import { Download, Sparkles } from 'lucide-react';
import type { ExternalMovie } from '../types/domain';
import { formatGenre, formatPercent, formatRating, yearLabel } from '../utils/locale';
import { MoviePoster } from './MoviePoster';

type ExternalMovieCardProps = {
  movie: ExternalMovie;
  onImport: (movie: ExternalMovie) => Promise<void>;
  busy?: boolean;
};

export function ExternalMovieCard({ movie, onImport, busy = false }: ExternalMovieCardProps) {
  const rating = formatRating(movie.externalRating);

  return (
    <article className="movieCard externalCard">
      <div className="movieCardLink">
        <MoviePoster movieId={movie.externalMovieId} title={movie.title} posterUrl={movie.posterUrl} />
        <div className="movieCardBody">
          <div>
            <h3>{movie.title}</h3>
            <p>{yearLabel(movie.releaseYear)}</p>
          </div>
          <div className="movieMeta">
            <span>Найдено</span>
            {rating && <span>★ {rating}</span>}
          </div>
          <div className="miniChips">
            {movie.genres.slice(0, 2).map((genre) => <span key={genre}>{formatGenre(genre)}</span>)}
          </div>
          <div className="matchBadge">
            <Sparkles size={15} />
            {formatPercent(movie.matchScore)}
          </div>
        </div>
      </div>
      <div className="ratingBar">
        <button disabled={busy} onClick={() => onImport(movie)} type="button">
          <Download size={15} />
          {movie.importedMovieId ? 'Открыть' : busy ? 'Добавляем...' : 'Добавить'}
        </button>
      </div>
    </article>
  );
}
