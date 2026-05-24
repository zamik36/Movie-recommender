import { RefreshCw } from 'lucide-react';
import { useEffect, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Hero } from '../components/Hero';
import { MovieGrid } from '../components/MovieGrid';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { Movie, RecommendationResponse } from '../types/domain';
import { formatGenre, formatStrategy } from '../utils/locale';

export function RecommendationsPage() {
  const { user } = useAuth();
  const lists = useMovieLists();
  const [response, setResponse] = useState<RecommendationResponse | null>(null);
  const [status, setStatus] = useState('Готово');

  async function loadRecommendations() {
    if (!user) return;
    setStatus('Считаем рекомендации...');
    const data = await api.recommendations(user.id, 20);
    setResponse(data);
    setStatus(formatStrategy(data.strategy));
  }

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
    await loadRecommendations();
  }

  useEffect(() => {
    loadRecommendations().catch((error) => setStatus(error.message));
  }, [user?.id]);

  const hero = response?.recommendations[0];

  return (
    <>
      <PageHeader
        eyebrow="Персональная лента"
        title="Рекомендации для вас"
        action={<button className="ghostButton" onClick={() => loadRecommendations().catch((error) => setStatus(error.message))}><RefreshCw size={18} /> Обновить</button>}
      />
      <Hero
        movie={hero}
        liked={hero ? lists.likedIds.has(hero.movieId) : false}
        watchlisted={hero ? lists.watchlistIds.has(hero.movieId) : false}
        onToggleLike={lists.toggleLike}
        onToggleWatchlist={lists.toggleWatchlist}
      />
      <Section title="Ваша подборка" subtitle={status}>
        {response?.tasteProfile && (
          <div className="tasteFilters">
            {response.tasteProfile.genres.slice(0, 4).map((item) => (
              <span key={`genre-${item.value}`}>{formatGenre(item.value)} · {Math.round(item.weight * 100)}%</span>
            ))}
            {response.tasteProfile.countries.slice(0, 3).map((item) => (
              <span key={`country-${item.value}`}>{item.value} · {Math.round(item.weight * 100)}%</span>
            ))}
            {response.tasteProfile.yearFrom && response.tasteProfile.yearTo && (
              <span>{response.tasteProfile.yearFrom}-{response.tasteProfile.yearTo}</span>
            )}
            {response.tasteProfile.movieLengthFrom && response.tasteProfile.movieLengthTo && (
              <span>{response.tasteProfile.movieLengthFrom}-{response.tasteProfile.movieLengthTo} мин</span>
            )}
            {response.tasteProfile.minimumRating && <span>Рейтинг от {response.tasteProfile.minimumRating}</span>}
          </div>
        )}
        <MovieGrid
          movies={response?.recommendations ?? []}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          showScore
          emptyText="Оцените несколько фильмов, чтобы улучшить рекомендации"
        />
      </Section>
    </>
  );
}
