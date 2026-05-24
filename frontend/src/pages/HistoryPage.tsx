import { useEffect, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { MovieGrid } from '../components/MovieGrid';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { Movie } from '../types/domain';
import { pluralizeMovies } from '../utils/locale';

export function HistoryPage() {
  const { user } = useAuth();
  const lists = useMovieLists();
  const [history, setHistory] = useState<Movie[]>([]);
  const [status, setStatus] = useState('');

  async function loadHistory() {
    if (!user) return;
    const data = await api.watchHistory(user.id);
    setHistory(data);
    setStatus(`${pluralizeMovies(data.length)} просмотрено`);
  }

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
    await loadHistory();
  }

  useEffect(() => {
    loadHistory().catch((error) => setStatus(error.message));
  }, [user?.id]);

  return (
    <>
      <PageHeader eyebrow="Память профиля" title="История просмотров" action={<span className="statusPill">{status}</span>} />
      <Section title="Ваши последние фильмы" subtitle="Фильмы попадают сюда, когда вы открываете карточку фильма.">
        <MovieGrid
          movies={history}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          emptyText="Пока нет просмотров"
        />
      </Section>
    </>
  );
}
