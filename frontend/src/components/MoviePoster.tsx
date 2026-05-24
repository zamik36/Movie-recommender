import { Film } from 'lucide-react';

type MoviePosterProps = {
  movieId: number;
  title: string;
  posterUrl?: string;
  large?: boolean;
};

export function MoviePoster({ movieId, title, posterUrl, large = false }: MoviePosterProps) {
  const className = `poster ${posterUrl ? 'imagePoster' : `tone-${movieTone(movieId)}`} ${large ? 'largePoster' : ''}`;

  if (posterUrl) {
    return (
      <div className={className}>
        <img src={posterUrl} alt={title} loading="lazy" />
      </div>
    );
  }

  return (
    <div className={className}>
      <Film size={large ? 46 : 28} />
      <span>{title.slice(0, 2).toUpperCase()}</span>
    </div>
  );
}

export function movieTone(movieId: number) {
  return Math.abs(movieId) % 8;
}
