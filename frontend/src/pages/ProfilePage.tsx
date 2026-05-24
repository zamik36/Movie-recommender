import { Bookmark, Heart, History, Star } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { useEffect, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { MovieShelf } from '../components/MovieGrid';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import { useMovieLists } from '../hooks/useMovieLists';
import type { Movie, UserProfile } from '../types/domain';
import { formatGenre, formatPercent } from '../utils/locale';

export function ProfilePage() {
  const { user } = useAuth();
  const lists = useMovieLists();
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [status, setStatus] = useState('Загружаем профиль...');

  async function loadProfile() {
    if (!user) return;
    const data = await api.profile(user.id);
    setProfile(data);
    setStatus('Профиль обновлён');
  }

  async function rate(movie: Movie, rating: number) {
    if (!user) return;
    await api.rate(user.id, movie.movieId, rating);
    await loadProfile();
  }

  useEffect(() => {
    loadProfile().catch((error) => setStatus(error.message));
  }, [user?.id]);

  return (
    <>
      <PageHeader eyebrow="Аккаунт" title={profile?.user.username ?? 'Профиль'} action={<span className="statusPill">{status}</span>} />
      <section className="profileHero">
        <div className="profileFace largeFace">{profile?.user.username.slice(0, 1).toUpperCase() ?? 'M'}</div>
        <div>
          <h2>{profile?.user.email}</h2>
          <p>Профиль вкуса обновляется после просмотров, лайков и оценок.</p>
        </div>
        <div className="profileStats wideStats">
          <ProfileStat icon={History} value={profile?.watchedCount ?? 0} label="Просмотров" />
          <ProfileStat icon={Star} value={profile?.ratedCount ?? 0} label="Оценок" />
          <ProfileStat icon={Heart} value={profile?.likedCount ?? 0} label="Лайков" />
          <ProfileStat icon={Bookmark} value={profile?.watchlistCount ?? 0} label="В списке" />
        </div>
      </section>

      <Section title="Профиль вкуса" subtitle="Жанры, которые сильнее всего проявляются в вашей истории.">
        <div className="tasteGrid">
          {(profile?.tasteProfile ?? []).map((item) => (
            <div className="tasteCard" key={item.genre}>
              <strong>{formatGenre(item.genre)}</strong>
              <span>{formatPercent(item.share)}</span>
              <div className="qualityMeter"><span style={{ width: formatPercent(item.share) }} /></div>
            </div>
          ))}
          {(!profile || profile.tasteProfile.length === 0) && <div className="emptyState">Оцените или откройте несколько фильмов, чтобы собрать профиль вкуса.</div>}
        </div>
      </Section>

      <Section title="Недавние просмотры" subtitle="Последние фильмы, которые открывались в профиле.">
        <MovieShelf
          movies={profile?.recentHistory ?? []}
          onRate={rate}
          likedIds={lists.likedIds}
          watchlistIds={lists.watchlistIds}
          onToggleLike={lists.toggleLike}
          onToggleWatchlist={lists.toggleWatchlist}
          emptyText="История просмотров пока пустая"
        />
      </Section>
    </>
  );
}

function ProfileStat({ icon: Icon, value, label }: { icon: LucideIcon; value: number; label: string }) {
  return (
    <span>
      <Icon size={18} />
      <strong>{value}</strong>
      <small>{label}</small>
    </span>
  );
}
