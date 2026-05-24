import { Layers3 } from 'lucide-react';
import { useEffect, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { MovieShelf } from '../components/MovieGrid';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { CollectionCategory, Movie } from '../types/domain';

export function CollectionsPage() {
  const { user } = useAuth();
  const lists = useMovieLists();
  const [collections, setCollections] = useState<CollectionCategory[]>([]);
  const [status, setStatus] = useState('Загружаем подборки...');

  async function loadCollections() {
    const data = await api.collectionCategories();
    setCollections(data);
    setStatus(`${data.length} подборок`);
  }

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
  }

  useEffect(() => {
    loadCollections().catch((error) => setStatus(error.message));
  }, []);

  return (
    <>
      <PageHeader eyebrow="Коллекции" title="Подборки по категориям" action={<span className="statusPill"><Layers3 size={16} /> {status}</span>} />
      {collections.map((collection) => (
        <Section key={collection.id} title={collection.title} subtitle={collection.subtitle}>
          <MovieShelf
            movies={collection.movies}
            onRate={rate}
            likedIds={lists.likedIds}
            watchlistIds={lists.watchlistIds}
            onToggleLike={lists.toggleLike}
            onToggleWatchlist={lists.toggleWatchlist}
          />
        </Section>
      ))}
      {collections.length === 0 && <div className="emptyState">{status}</div>}
    </>
  );
}
