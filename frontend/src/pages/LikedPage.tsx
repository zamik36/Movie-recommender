import { Heart } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { MovieGrid } from '../components/MovieGrid';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { Movie } from '../types/domain';

export function LikedPage() {
  const { user } = useAuth();
  const lists = useMovieLists();

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
  }

  return (
    <>
      <PageHeader eyebrow="Личный вкус" title="Понравившиеся фильмы" action={<span className="statusPill"><Heart size={16} /> {lists.liked.length}</span>} />
      <Section title="Ваши лайки" subtitle="Фильмы, которые вы отметили сердцем.">
        <MovieGrid
          movies={lists.liked}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          emptyText="Пока нет лайкнутых фильмов"
        />
      </Section>
    </>
  );
}
