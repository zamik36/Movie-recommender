import { Bookmark } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { MovieGrid } from '../components/MovieGrid';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { Movie } from '../types/domain';

export function WatchlistPage() {
  const { user } = useAuth();
  const lists = useMovieLists();

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
  }

  return (
    <>
      <PageHeader eyebrow="На вечер" title="Список к просмотру" action={<span className="statusPill"><Bookmark size={16} /> {lists.watchlist.length}</span>} />
      <Section title="Сохранённые фильмы" subtitle="Фильмы, которые вы отложили на потом.">
        <MovieGrid
          movies={lists.watchlist}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          emptyText="Список к просмотру пока пуст"
        />
      </Section>
    </>
  );
}
