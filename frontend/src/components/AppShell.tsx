import {
  Bookmark,
  Compass,
  Film,
  Heart,
  History,
  Layers3,
  LogOut,
  Sparkles,
  UserRound,
} from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { MoviePoster } from './MoviePoster';
import type { Movie } from '../types/domain';
import { formatGenre } from '../utils/locale';

type NavItem = {
  to: string;
  label: string;
  icon: LucideIcon;
};

const navItems: NavItem[] = [
  { to: '/', label: 'Главная', icon: Compass },
  { to: '/recommendations', label: 'Для вас', icon: Sparkles },
  { to: '/movies', label: 'Фильмы', icon: Film },
  { to: '/likes', label: 'Любимое', icon: Heart },
  { to: '/watchlist', label: 'Смотреть позже', icon: Bookmark },
  { to: '/history', label: 'История', icon: History },
  { to: '/collections', label: 'Подборки', icon: Layers3 },
  { to: '/profile', label: 'Профиль', icon: UserRound },
];

const sidebarGenres = ['Action', 'Adventure', 'Drama', 'Sci-Fi', 'Thriller', 'Comedy', 'Romance', 'Horror'];

export function AppShell() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [tonightPick, setTonightPick] = useState<Movie | null>(null);

  useEffect(() => {
    if (!user) {
      setTonightPick(null);
      return;
    }
    api.recommendations(user.id, 1)
      .then((response) => setTonightPick(response.recommendations[0] ?? null))
      .catch(() => setTonightPick(null));
  }, [user?.id]);

  function handleLogout() {
    logout();
    navigate('/login');
  }

  return (
    <main className="appShell">
      <aside className="sidebar">
        <div className="avatar">
          <span>{user?.username.slice(0, 1).toUpperCase()}</span>
        </div>

        <nav className="sideNav" aria-label="Основная навигация">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink key={item.to} to={item.to} end={item.to === '/'}>
                <Icon size={19} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebarGenres">
          <span>Жанры</span>
          {sidebarGenres.map((genre) => (
            <NavLink key={genre} to={`/movies?genre=${encodeURIComponent(genre)}`}>
              {formatGenre(genre)}
            </NavLink>
          ))}
        </div>

        {tonightPick && (
          <Link className="tonightPick" to={`/movies/${tonightPick.movieId}`}>
            <div className="miniPoster">
              <MoviePoster movieId={tonightPick.movieId} title={tonightPick.title} posterUrl={tonightPick.posterUrl} />
            </div>
            <div>
              <span>Подборка вечера</span>
              <strong>{tonightPick.title}</strong>
              <small>{tonightPick.externalRating ? `★ ${tonightPick.externalRating.toFixed(1)}` : 'Перейти к фильму'}</small>
            </div>
          </Link>
        )}

        <button className="logoutButton" onClick={handleLogout} type="button">
          <LogOut size={18} />
          Выйти
        </button>
      </aside>

      <section className="content">
        <Outlet />
      </section>
    </main>
  );
}
