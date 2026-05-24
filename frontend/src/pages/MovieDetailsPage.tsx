import { ArrowLeft, BadgeCheck, Bookmark, Heart } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { MovieGrid } from '../components/MovieGrid';
import { MoviePoster } from '../components/MoviePoster';
import { RatingButtons } from '../components/RatingButtons';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { Movie, RecommendationResponse } from '../types/domain';
import { formatGenre, formatPercent, yearLabel } from '../utils/locale';

export function MovieDetailsPage() {
  const { movieId } = useParams();
  const { user } = useAuth();
  const lists = useMovieLists();
  const [movie, setMovie] = useState<Movie | null>(null);
  const [similar, setSimilar] = useState<Movie[]>([]);
  const [recommendations, setRecommendations] = useState<RecommendationResponse | null>(null);
  const [status, setStatus] = useState('');

  const id = Number(movieId);
  const related = useMemo(() => similar.filter((item) => item.movieId !== id).slice(0, 8), [id, similar]);

  async function load() {
    if (!Number.isFinite(id)) return;
    const loadedMovie = await api.movie(id);
    let enrichedMovie = loadedMovie;
    if ((loadedMovie.source === 'TMDB' || loadedMovie.source === 'POISK_KINO') && loadedMovie.sourceMovieId) {
      const match = await api.externalMatch(loadedMovie.sourceMovieId, user?.id).catch(() => undefined);
      if (match) {
        enrichedMovie = { ...loadedMovie, matchScore: match.matchScore, matchReasons: match.matchReasons };
      }
    }
    setMovie(enrichedMovie);
    setStatus('Фильм загружен');
    if (user) {
      await api.recordWatch(user.id, loadedMovie.movieId).catch(() => undefined);
      api.recommendations(user.id, 15).then(setRecommendations).catch(() => undefined);
    }
    if (loadedMovie.genres[0]) {
      api.genre(loadedMovie.genres[0]).then(setSimilar).catch(() => setSimilar([]));
    }
  }

  async function rate(target: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, target.movieId, rating);
    setStatus(`Оценка: ${rating}`);
  }

  useEffect(() => {
    load().catch((exception) => setStatus(exception instanceof Error ? exception.message : 'Не удалось загрузить фильм'));
  }, [id, user?.id]);

  if (!movie) {
    return <div className="emptyState">{status || 'Загружаем фильм...'}</div>;
  }

  return (
    <>
      <Link to="/movies" className="backLink"><ArrowLeft size={18} /> Назад в каталог</Link>
      <section className="detailHero">
        <MoviePoster movieId={movie.movieId} title={movie.title} posterUrl={movie.posterUrl} large />
        <div className="detailCopy">
          <span className="eyebrow">Подборка для просмотра</span>
          <h1>{movie.title}</h1>
          <div className="heroMeta">
            <span>{yearLabel(movie.releaseYear)}</span>
            {movie.genres.map((genre) => <span key={genre}>{formatGenre(genre)}</span>)}
          </div>
          <p>{movie.description || 'Описание недоступно, но фильм можно оценить и использовать для улучшения рекомендаций.'}</p>
          {movie.matchScore != null && (
            <div className="matchPanel">
              <strong><BadgeCheck size={18} /> Подходит на {formatPercent(movie.matchScore)}</strong>
              {movie.matchReasons?.map((reason) => <span key={reason}>{reason}</span>)}
            </div>
          )}
          <div className="heroActions">
            <button className="ghostButton" type="button" onClick={() => lists.toggleLike(movie)}>
              <Heart size={18} fill={lists.likedIds.has(movie.movieId) ? 'currentColor' : 'none'} />
              Нравится
            </button>
            <button className="ghostButton" type="button" onClick={() => lists.toggleWatchlist(movie)}>
              <Bookmark size={18} fill={lists.watchlistIds.has(movie.movieId) ? 'currentColor' : 'none'} />
              В список
            </button>
          </div>
          <RatingButtons movie={movie} onRate={rate} />
          <span className="statusPill">{status}</span>
        </div>
      </section>

      <Section title="Похожие по жанру" subtitle={movie.genres[0] ? `Ещё фильмы в жанре ${formatGenre(movie.genres[0])}` : 'Ещё фильмы из каталога'}>
        <MovieGrid
          movies={related}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          emptyText="Похожие фильмы не найдены"
        />
      </Section>

      <Section title="Также рекомендуем" subtitle="Персональная подборка для вашего профиля">
        <MovieGrid
          movies={recommendations?.recommendations ?? []}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          showScore
          emptyText="Пока нет рекомендаций"
        />
      </Section>
    </>
  );
}
