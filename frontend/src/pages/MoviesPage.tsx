import { PlusCircle, RefreshCw, Search } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { ExternalMovieCard } from '../components/ExternalMovieCard';
import { MovieGrid } from '../components/MovieGrid';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { ExternalMovie, Movie } from '../types/domain';
import { formatGenre, pluralizeMovies } from '../utils/locale';

const availableGenres = ['Action', 'Adventure', 'Animation', 'Comedy', 'Crime', 'Drama', 'Fantasy', 'Horror', 'Mystery', 'Romance', 'Sci-Fi', 'Thriller'];
const availableCountries = ['США', 'Россия', 'СССР', 'Великобритания', 'Франция', 'Германия', 'Канада', 'Япония', 'Корея Южная'];

export function MoviesPage() {
  const { user } = useAuth();
  const lists = useMovieLists();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [movies, setMovies] = useState<Movie[]>([]);
  const [externalMovies, setExternalMovies] = useState<ExternalMovie[]>([]);
  const [query, setQuery] = useState('');
  const [genre, setGenre] = useState(searchParams.get('genre') ?? '');
  const [country, setCountry] = useState('');
  const [yearFrom, setYearFrom] = useState('');
  const [yearTo, setYearTo] = useState('');
  const [minRating, setMinRating] = useState('7');
  const [status, setStatus] = useState('');
  const [externalStatus, setExternalStatus] = useState('Введите название, чтобы найти больше вариантов.');
  const [importingId, setImportingId] = useState<number | null>(null);

  const genres = useMemo(() => Array.from(new Set([...availableGenres, ...movies.flatMap((movie) => movie.genres)])).sort(), [movies]);
  const countries = useMemo(() => Array.from(new Set([...availableCountries, ...movies.flatMap((movie) => movie.countries ?? [])])).sort(), [movies]);

  async function loadCatalog() {
    setStatus('Обновляем подборку...');
    const data = await api.movies({
      query: query.trim(),
      genre,
      country,
      yearFrom,
      yearTo,
      minRating,
      userId: user?.id,
    });
    setMovies(data);
    setStatus(pluralizeMovies(data.length));
  }

  async function searchInternet() {
    if (!query.trim()) {
      setExternalStatus('Введите название фильма для поиска.');
      return;
    }
    setExternalStatus('Ищем подходящие фильмы...');
    const response = await api.externalSearch(query.trim(), user?.id);
    setExternalMovies(response.results);
    setExternalStatus(response.results.length ? `Найдено: ${response.results.length}` : 'Ничего не найдено.');
  }

  async function importExternal(movie: ExternalMovie) {
    if (movie.importedMovieId) {
      navigate(`/movies/${movie.importedMovieId}`);
      return;
    }
    setImportingId(movie.externalMovieId);
    try {
      const imported = await api.importExternalMovie(movie.externalMovieId, user?.id);
      setExternalStatus(`Фильм «${imported.title}» добавлен в каталог.`);
      navigate(`/movies/${imported.movieId}`);
    } finally {
      setImportingId(null);
    }
  }

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
  }

  useEffect(() => {
    loadCatalog().catch((error) => setStatus(error.message));
  }, [user?.id, genre, country]);

  return (
    <>
      <PageHeader eyebrow="Каталог" title="Фильмы" action={<span className="statusPill">{status}</span>} />
      <div className="toolbar">
        <div className="searchBox">
          <Search size={18} />
          <input placeholder="Найти фильм" value={query} onChange={(event) => setQuery(event.target.value)} />
        </div>
        <select value={genre} onChange={(event) => setGenre(event.target.value)}>
          <option value="">Все жанры</option>
          {genres.map((item) => <option key={item} value={item}>{formatGenre(item)}</option>)}
        </select>
        <select value={country} onChange={(event) => setCountry(event.target.value)}>
          <option value="">Все страны</option>
          {countries.map((item) => <option key={item} value={item}>{item}</option>)}
        </select>
        <input className="compactInput" placeholder="Год от" value={yearFrom} onChange={(event) => setYearFrom(event.target.value)} />
        <input className="compactInput" placeholder="Год до" value={yearTo} onChange={(event) => setYearTo(event.target.value)} />
        <input className="compactInput" placeholder="Рейтинг от" value={minRating} onChange={(event) => setMinRating(event.target.value)} />
        <button className="iconButton" onClick={() => loadCatalog().catch((error) => setStatus(error.message))} title="Обновить каталог" type="button">
          <RefreshCw size={18} />
        </button>
        <button className="ghostButton wideButton" onClick={() => searchInternet().catch((error) => setExternalStatus(error.message))} type="button">
          <PlusCircle size={18} />
          Найти ещё
        </button>
      </div>

      <Section title="Каталог" subtitle="Фильмы, которые уже готовы к просмотру и рекомендациям.">
        <MovieGrid
          movies={movies}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          emptyText="По текущим фильтрам ничего не найдено"
        />
      </Section>

      <Section title="Дополнительные результаты" subtitle={externalStatus}>
        <div className="movieGrid">
          {externalMovies.map((movie) => (
            <ExternalMovieCard key={movie.externalMovieId} movie={movie} onImport={importExternal} busy={importingId === movie.externalMovieId} />
          ))}
        </div>
        {externalMovies.length === 0 && <div className="emptyState">Начните поиск, чтобы добавить новый фильм в каталог.</div>}
      </Section>
    </>
  );
}
