import { useCallback, useEffect, useMemo, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import type { Movie } from '../types/domain';

export function useMovieLists() {
  const { user } = useAuth();
  const [liked, setLiked] = useState<Movie[]>([]);
  const [watchlist, setWatchlist] = useState<Movie[]>([]);

  const refreshLists = useCallback(async () => {
    if (!user) {
      setLiked([]);
      setWatchlist([]);
      return;
    }
    const [likedMovies, watchlistMovies] = await Promise.all([
      api.likes(user.id),
      api.watchlist(user.id),
    ]);
    setLiked(likedMovies);
    setWatchlist(watchlistMovies);
  }, [user]);

  useEffect(() => {
    refreshLists().catch(() => undefined);
  }, [refreshLists]);

  const likedIds = useMemo(() => new Set(liked.map((movie) => movie.movieId)), [liked]);
  const watchlistIds = useMemo(() => new Set(watchlist.map((movie) => movie.movieId)), [watchlist]);

  async function toggleLike(movie: Movie) {
    if (!user) return;
    if (likedIds.has(movie.movieId)) {
      await api.removeLike(user.id, movie.movieId);
      setLiked((current) => current.filter((item) => item.movieId !== movie.movieId));
      return;
    }
    await api.addLike(user.id, movie.movieId);
    setLiked((current) => [movie, ...current.filter((item) => item.movieId !== movie.movieId)]);
  }

  async function toggleWatchlist(movie: Movie) {
    if (!user) return;
    if (watchlistIds.has(movie.movieId)) {
      await api.removeFromWatchlist(user.id, movie.movieId);
      setWatchlist((current) => current.filter((item) => item.movieId !== movie.movieId));
      return;
    }
    await api.addToWatchlist(user.id, movie.movieId);
    setWatchlist((current) => [movie, ...current.filter((item) => item.movieId !== movie.movieId)]);
  }

  return {
    liked,
    watchlist,
    likedIds,
    watchlistIds,
    refreshLists,
    toggleLike,
    toggleWatchlist,
  };
}
