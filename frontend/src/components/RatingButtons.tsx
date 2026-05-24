import { Star } from 'lucide-react';
import type { Movie } from '../types/domain';

export function RatingButtons({ movie, onRate }: { movie: Movie; onRate: (movie: Movie, rating: number) => Promise<void> }) {
  return (
    <div className="ratingBar detailRatings">
      {[1, 2, 3, 4, 5].map((rating) => (
        <button key={rating} onClick={() => onRate(movie, rating)}>
          <Star size={16} />
          {rating}
        </button>
      ))}
    </div>
  );
}
