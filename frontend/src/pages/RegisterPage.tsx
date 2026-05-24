import {
  Bookmark,
  Check,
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
  Sparkles,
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

const genres = ['Action', 'Adventure', 'Drama', 'Sci-Fi', 'Thriller'];

export function RegisterPage() {
  const { register, user } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [termsAccepted, setTermsAccepted] = useState(true);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (user) return <Navigate to="/" replace />;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (password !== confirmPassword) {
      setError('Пароли не совпадают');
      return;
    }
    if (!termsAccepted) {
      setError('Подтвердите согласие с правилами сервиса');
      return;
    }

    setSubmitting(true);
    setError('');
    try {
      await register(username, email, password);
      navigate('/');
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'Не удалось зарегистрироваться');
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

        <div className="authGenres">
          <small>Жанры</small>
          {genres.map((genre) => <span key={genre}>{genre === 'Sci-Fi' ? 'Фантастика' : genre === 'Action' ? 'Боевик' : genre === 'Adventure' ? 'Приключения' : genre === 'Drama' ? 'Драма' : 'Триллер'}</span>)}
        </div>

        <div className="authTheme">
          <span><Moon size={17} /> Тёмная тема</span>
          <span>Профиль</span>
        </div>
      </aside>

      <section className="authVisual registerVisual">
        <div className="registerCopy">
          <span className="eyebrow">Добро пожаловать в CineMind</span>
          <h1>Ваш следующий отличный фильм уже рядом</h1>
          <p>Персональные подборки, сохранённые списки и история просмотров в одном спокойном интерфейсе.</p>
          <div className="authFeature">
            <Sparkles size={32} />
            <strong>Точные рекомендации</strong>
            <span>Подборки постепенно подстраиваются под ваши оценки и просмотры.</span>
          </div>
          <div className="authFeature">
            <Bookmark size={32} />
            <strong>Списки и закладки</strong>
            <span>Сохраняйте фильмы, к которым хочется вернуться позже.</span>
          </div>
          <div className="authFeature">
            <History size={32} />
            <strong>История вкуса</strong>
            <span>Просмотры и оценки помогают делать подборки лучше.</span>
          </div>
        </div>
        <div className="registerPosterWall" aria-hidden="true">
          <span />
          <span />
          <span />
          <span />
        </div>
      </section>

      <form className="authCard" onSubmit={handleSubmit}>
        <div className="stepBars" aria-hidden="true">
          <span />
          <span />
          <span />
        </div>

        <div>
          <span className="eyebrow">Новый профиль</span>
          <h2>Регистрация</h2>
          <p>Создайте профиль вкуса, чтобы сохранять фильмы и получать точные рекомендации.</p>
        </div>

        <label>
          Логин
          <span className="fieldIcon">
            <UserRound size={18} />
            <input value={username} minLength={3} onChange={(event) => setUsername(event.target.value)} />
          </span>
        </label>

        <label>
          Почта
          <span className="fieldIcon">
            <Mail size={18} />
            <input value={email} type="email" onChange={(event) => setEmail(event.target.value)} />
          </span>
        </label>

        <label>
          Пароль
          <span className="fieldIcon">
            <Lock size={18} />
            <input value={password} minLength={8} type={showPassword ? 'text' : 'password'} onChange={(event) => setPassword(event.target.value)} />
            <button className="fieldActionButton" onClick={() => setShowPassword((value) => !value)} type="button" title={showPassword ? 'Скрыть пароль' : 'Показать пароль'}>
              <Eye size={17} />
            </button>
          </span>
        </label>

        <label>
          Повторите пароль
          <span className="fieldIcon">
            <Lock size={18} />
            <input value={confirmPassword} minLength={8} type={showConfirmPassword ? 'text' : 'password'} onChange={(event) => setConfirmPassword(event.target.value)} />
            <button className="fieldActionButton" onClick={() => setShowConfirmPassword((value) => !value)} type="button" title={showConfirmPassword ? 'Скрыть пароль' : 'Показать пароль'}>
              <Eye size={17} />
            </button>
          </span>
        </label>

        <label className="authCheck authTerms">
          <input checked={termsAccepted} type="checkbox" onChange={(event) => setTermsAccepted(event.target.checked)} />
          <Check size={16} />
          Я согласен с правилами сервиса
        </label>

        {error && <div className="formError">{error}</div>}

        <button className="primaryAction" disabled={submitting}>
          <Play size={18} fill="currentColor" />
          {submitting ? 'Создаём...' : 'Начать смотреть'}
        </button>

        <p className="authSwitch">Уже есть аккаунт? <Link to="/login">Войти</Link></p>
      </form>
    </main>
  );
}
