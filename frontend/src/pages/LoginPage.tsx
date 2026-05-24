import {
  Bookmark,
  Clapperboard,
  Compass,
  Eye,
  Film,
  Heart,
  History,
  Layers3,
  Lock,
  Mail,
  Moon,
  Play,
  UserRound,
} from 'lucide-react';
import { FormEvent, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

const navigationItems = [
  { label: 'Главная', icon: Compass, active: true },
  { label: 'Для вас', icon: Heart },
  { label: 'Фильмы', icon: Film },
  { label: 'Любимое', icon: Heart },
  { label: 'Смотреть позже', icon: Bookmark },
  { label: 'История', icon: History },
  { label: 'Подборки', icon: Layers3 },
  { label: 'Профиль', icon: UserRound },
];

export function LoginPage() {
  const { login, user } = useAuth();
  const navigate = useNavigate();
  const [usernameOrEmail, setUsernameOrEmail] = useState('demo');
  const [password, setPassword] = useState('demo12345');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (user) return <Navigate to="/" replace />;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await login(usernameOrEmail, password);
      navigate('/');
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'Не удалось войти');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="authPage">
      <aside className="authRail">
        <div className="authBrand">
          <span className="brandMark"><Clapperboard size={26} /></span>
          <strong>CineMind</strong>
        </div>

        <nav className="authNav" aria-label="Preview navigation">
          {navigationItems.map((item) => {
            const Icon = item.icon;
            return (
              <span className={item.active ? 'active' : undefined} key={item.label}>
                <Icon size={18} />
                {item.label}
              </span>
            );
          })}
        </nav>

        <div className="authTheme">
          <span><Moon size={17} /> Тёмная тема</span>
          <span>Профиль</span>
        </div>
      </aside>

      <section className="authVisual loginVisual" aria-label="Cinematic preview">
        <div className="cinemaSign">CINEMIND</div>
        <div className="fakeBillboard">
          <span>Подборка вечера</span>
          <strong>Фильм под настроение</strong>
          <small>Детектив · высокая оценка · ваш вкус</small>
        </div>
        <div className="authPosterStack" aria-hidden="true">
          <span />
          <span />
          <span />
        </div>
      </section>

      <form className="authCard" onSubmit={handleSubmit}>
        <div>
          <span className="eyebrow">С возвращением</span>
          <h2>Вход</h2>
          <p>Откройте персональные рекомендации, списки к просмотру и историю фильмов.</p>
        </div>

        <label>
          Логин или почта
          <span className="fieldIcon">
            <Mail size={18} />
            <input value={usernameOrEmail} onChange={(event) => setUsernameOrEmail(event.target.value)} />
          </span>
        </label>

        <label>
          Пароль
          <span className="fieldIcon">
            <Lock size={18} />
            <input value={password} type={showPassword ? 'text' : 'password'} onChange={(event) => setPassword(event.target.value)} />
            <button className="fieldActionButton" onClick={() => setShowPassword((value) => !value)} type="button" title={showPassword ? 'Скрыть пароль' : 'Показать пароль'}>
              <Eye size={17} />
            </button>
          </span>
        </label>

        <p className="demoHint">Демо-доступ: <strong>demo</strong> / <strong>demo12345</strong></p>
        {error && <div className="formError">{error}</div>}

        <button className="primaryAction" disabled={submitting}>
          <Play size={18} fill="currentColor" />
          {submitting ? 'Входим...' : 'Войти'}
        </button>

        <Link className="secondaryAction" to="/register">Создать аккаунт</Link>
      </form>
    </main>
  );
}
