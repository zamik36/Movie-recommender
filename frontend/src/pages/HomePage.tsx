import { Search } from 'lucide-react';
import type { ReactNode } from 'react';
import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Hero } from '../components/Hero';
import { MovieShelf } from '../components/MovieGrid';
import { useMovieLists } from '../hooks/useMovieLists';
import type { CollectionCategory, Movie, RecommendationFilters, RecommendationResponse, UserProfile } from '../types/domain';
import { formatGenre, formatPercent, formatStrategy } from '../utils/locale';

export function HomePage() {
  const { user } = useAuth();
  const lists = useMovieLists();
  const [movies, setMovies] = useState<Movie[]>([]);
  const [recommendations, setRecommendations] = useState<RecommendationResponse | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [history, setHistory] = useState<Movie[]>([]);
  const [collections, setCollections] = useState<CollectionCategory[]>([]);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('Загружаем витрину...');
  const [filters, setFilters] = useState<RecommendationFilters>({});

  const heroMovie = recommendations?.recommendations[0] ?? movies[0];
  const recentGenre = history[0]?.genres[0];
  const becauseWatched = useMemo(() => {
    if (!recentGenre) return collections[0]?.movies ?? movies.slice(0, 20);
    return movies.filter((movie) => movie.genres.includes(recentGenre)).slice(0, 20);
  }, [collections, history, movies, recentGenre]);

  async function loadDashboard() {
    if (!user) return;
    const [catalog, recs, userProfile, watchHistory, categoryRows] = await Promise.all([
      api.movies().catch(() => []),
      api.recommendations(user.id, 20, filters).catch(() => null),
      api.profile(user.id).catch(() => null),
      api.watchHistory(user.id).catch(() => []),
      api.collectionCategories().catch(() => []),
    ]);
    setMovies(catalog);
    setRecommendations(recs);
    setProfile(userProfile);
    setHistory(watchHistory);
    setCollections(categoryRows);
    setStatus('Готово');
  }

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
    await loadDashboard();
  }

  useEffect(() => {
    loadDashboard().catch((error) => setStatus(error.message));
  }, [user?.id, filters]);

  const filteredRecommendations = (recommendations?.recommendations ?? []).filter((movie) =>
    movie.title.toLowerCase().includes(query.trim().toLowerCase()),
  );

  return (
    <div className="dashboardLayout">
      <section className="mainColumn">
        <header className="topBar">
          <p>
            Добрый вечер, <strong>{user?.username ?? 'зритель'}</strong>
          </p>
          <div className="topSearch">
            <Search size={19} />
            <input
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            placeholder="Найти фильм или жанр"
            />
          </div>
        </header>

        <Hero
          movie={heroMovie}
          liked={heroMovie ? lists.likedIds.has(heroMovie.movieId) : false}
          watchlisted={heroMovie ? lists.watchlistIds.has(heroMovie.movieId) : false}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
        />

        <MovieSection title="Для вас" to="/recommendations">
          <MovieShelf
            movies={filteredRecommendations.length ? filteredRecommendations : recommendations?.recommendations ?? []}
            onRate={rate}
            likedIds={lists.likedIds}
            watchlistIds={lists.watchlistIds}
            onToggleLike={lists.toggleLike}
            onToggleWatchlist={lists.toggleWatchlist}
            showScore
          />
        </MovieSection>

        <MovieSection title={recentGenre ? `Похоже на ${formatGenre(recentGenre)}` : 'Популярное по жанрам'} to="/collections">
          <MovieShelf
            movies={becauseWatched}
            onRate={rate}
            likedIds={lists.likedIds}
            watchlistIds={lists.watchlistIds}
            onToggleLike={lists.toggleLike}
            onToggleWatchlist={lists.toggleWatchlist}
          />
        </MovieSection>

        {collections.slice(0, 2).map((collection) => (
          <MovieSection key={collection.id} title={collection.title} to="/collections">
            <MovieShelf
              movies={collection.movies}
              onRate={rate}
              likedIds={lists.likedIds}
              watchlistIds={lists.watchlistIds}
              onToggleLike={lists.toggleLike}
              onToggleWatchlist={lists.toggleWatchlist}
            />
          </MovieSection>
        ))}
      </section>

      <aside className="rightRail">
        <ProfilePanel profile={profile} />
        <RefinePanel
          onApply={(nextFilters) => {
            setFilters(nextFilters);
            setStatus('Применяем фильтры рекомендаций...');
          }}
        />
        <TastePanel profile={profile} />
        <QualityPanel status={status} strategy={recommendations?.strategy} />
      </aside>
    </div>
  );
}

function MovieSection({ title, to, children }: { title: string; to: string; children: ReactNode }) {
  return (
    <section className="shelfSection">
      <div className="shelfHeader">
        <h2>{title}</h2>
        <Link to={to}>See all</Link>
      </div>
      {children}
    </section>
  );
}

function ProfilePanel({ profile }: { profile: UserProfile | null }) {
  const username = profile?.user.username ?? 'Зритель';
  return (
    <div className="railPanel profilePanel">
      <div className="profileFace">{username.slice(0, 1).toUpperCase()}</div>
      <div>
        <h3>{username}</h3>
        <p>Ваш профиль вкуса</p>
      </div>
      <div className="profileStats">
        <Stat value={profile?.watchedCount ?? 0} label="Watched" />
        <Stat value={profile?.watchlistCount ?? 0} label="Watchlist" />
        <Stat value={profile?.likedCount ?? 0} label="Liked" />
      </div>
    </div>
  );
}

function Stat({ value, label }: { value: number; label: string }) {
  return (
    <span>
      <strong>{value}</strong>
      <small>{label}</small>
    </span>
  );
}

function RefinePanel({ onApply }: { onApply: (filters: RecommendationFilters) => void }) {
  const [mood, setMood] = useState<'exciting' | 'thoughtful' | 'dark'>('thoughtful');
  const [pace, setPace] = useState<'slow' | 'medium' | 'fast'>('medium');
  const [minimumRating, setMinimumRating] = useState(7);

  const genreByMood = {
    exciting: 'Action',
    thoughtful: 'Drama',
    dark: 'Thriller',
  };
  const lengthByPace = {
    slow: { movieLengthFrom: 120, movieLengthTo: 220 },
    medium: { movieLengthFrom: 85, movieLengthTo: 150 },
    fast: { movieLengthFrom: 60, movieLengthTo: 115 },
  };

  function apply() {
    onApply({
      genre: genreByMood[mood],
      minimumRating,
      ...lengthByPace[pace],
    });
  }

  return (
    <div className="railPanel refinePanel">
      <h3>Настроить подборку</h3>
      <label>Настроение</label>
      <div className="segmented">
        <button className={mood === 'exciting' ? 'active hot' : ''} onClick={() => setMood('exciting')} type="button">Драйв</button>
        <button className={mood === 'thoughtful' ? 'active' : ''} onClick={() => setMood('thoughtful')} type="button">Глубина</button>
        <button className={mood === 'dark' ? 'active' : ''} onClick={() => setMood('dark')} type="button">Напряжение</button>
      </div>
      <label>Темп</label>
      <div className="segmented">
        <button className={pace === 'slow' ? 'active' : ''} onClick={() => setPace('slow')} type="button">Спокойный</button>
        <button className={pace === 'medium' ? 'active' : ''} onClick={() => setPace('medium')} type="button">Средний</button>
        <button className={pace === 'fast' ? 'active' : ''} onClick={() => setPace('fast')} type="button">Быстрый</button>
      </div>
      <label>Оценка от</label>
      <div className="ratingScale">
        <span>0</span>
        <input
          aria-label="Min Rating"
          max="10"
          min="0"
          onChange={(event) => setMinimumRating(Number(event.target.value))}
          step="0.5"
          type="range"
          value={minimumRating}
        />
        <strong>{minimumRating.toFixed(1)}</strong>
        <span>10</span>
      </div>
      <button className="applyButton" onClick={apply} type="button">Применить</button>
    </div>
  );
}

function TastePanel({ profile }: { profile: UserProfile | null }) {
  return (
    <div className="railPanel">
      <div className="railHeader">
        <h3>Ваш вкус</h3>
        <Link to="/profile">Подробнее</Link>
      </div>
      <div className="tasteBars">
        {(profile?.tasteProfile ?? []).slice(0, 4).map((item) => (
          <div key={item.genre}>
            <span>{formatGenre(item.genre)}</span>
            <div><i style={{ width: formatPercent(item.share) }} /></div>
            <strong>{formatPercent(item.share)}</strong>
          </div>
        ))}
        {(!profile || profile.tasteProfile.length === 0) && <p className="mutedText">Оцените несколько фильмов, чтобы появился профиль вкуса.</p>}
      </div>
    </div>
  );
}

function QualityPanel({ status, strategy }: { status: string; strategy?: string }) {
  return (
    <div className="railPanel">
      <h3>Текущая подборка</h3>
      <div className="qualityRow">
        <span>Основа</span>
        <strong>{strategy ? formatStrategy(strategy) : '...'}</strong>
      </div>
      <p className="mutedText">{status}</p>
    </div>
  );
}
