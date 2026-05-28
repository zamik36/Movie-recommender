const genreLabels: Record<string, string> = {
  Action: 'Боевик',
  Adventure: 'Приключения',
  Animation: 'Анимация',
  Children: 'Семейное',
  Comedy: 'Комедия',
  Crime: 'Криминал',
  Documentary: 'Документальное',
  Drama: 'Драма',
  Fantasy: 'Фэнтези',
  'Film-Noir': 'Нуар',
  Horror: 'Ужасы',
  Musical: 'Мюзикл',
  Mystery: 'Детектив',
  Romance: 'Романтика',
  'Sci-Fi': 'Фантастика',
  Thriller: 'Триллер',
  War: 'Военное',
  Western: 'Вестерн',
  IMAX: 'IMAX',
  '(no genres listed)': 'Без жанра',
};

const strategyLabels: Record<string, string> = {
  onnx_lstm: 'персональная подборка',
  popular_fallback: 'популярное сейчас',
  feature_profile_poiskkino: 'по вашему вкусу',
  lstm_filter_profile: 'персонально для вас',
  heuristic_filter_profile: 'по вашему вкусу',
  lstm_ranked_pipeline: 'персонально для вас',
  heuristic_ranked_pipeline: 'по вашему вкусу',
  popular_cached_fallback: 'популярное сейчас',
};

export function formatGenre(genre: string) {
  return genreLabels[genre] ?? genre;
}

export function formatStrategy(strategy: string) {
  return strategyLabels[strategy] ?? strategy.replaceAll('_', ' ');
}

export function pluralizeMovies(count: number) {
  const mod10 = count % 10;
  const mod100 = count % 100;
  if (mod10 === 1 && mod100 !== 11) return `${count} фильм`;
  if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return `${count} фильма`;
  return `${count} фильмов`;
}

export function formatPercent(value?: number | null) {
  const normalized = typeof value === 'number' && value <= 1 ? value * 100 : value;
  return `${Math.round(normalized ?? 0)}%`;
}

export function formatRating(value?: number | null) {
  return typeof value === 'number' && Number.isFinite(value) ? value.toFixed(1) : null;
}

export function yearLabel(year?: number) {
  return year ? String(year) : 'год неизвестен';
}
