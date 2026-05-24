package com.example.cinema.config;

import com.example.cinema.entity.Movie;
import com.example.cinema.entity.Rating;
import com.example.cinema.entity.User;
import com.example.cinema.repository.MovieRepository;
import com.example.cinema.repository.RatingRepository;
import com.example.cinema.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner seedDemoData(
            MovieRepository movieRepository,
            UserRepository userRepository,
            RatingRepository ratingRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (movieRepository.count() == 0) {
                movieRepository.save(new Movie(1L, "Toy Story (1995)", "Adventure|Animation|Children|Comedy|Fantasy", "", "A warm family animation classic."));
                movieRepository.save(new Movie(2L, "Jumanji (1995)", "Adventure|Children|Fantasy", "", "A magical board game changes everything."));
                movieRepository.save(new Movie(318L, "The Shawshank Redemption (1994)", "Crime|Drama", "", "Hope and friendship inside prison walls."));
                movieRepository.save(new Movie(356L, "Forrest Gump (1994)", "Comedy|Drama|Romance|War", "", "A life story crossing decades of American history."));
                movieRepository.save(new Movie(593L, "The Silence of the Lambs (1991)", "Crime|Horror|Thriller", "", "A tense psychological thriller."));
                movieRepository.save(new Movie(296L, "Pulp Fiction (1994)", "Comedy|Crime|Drama|Thriller", "", "Interwoven crime stories with sharp dialogue."));
                movieRepository.save(new Movie(260L, "Star Wars: Episode IV - A New Hope (1977)", "Action|Adventure|Sci-Fi", "", "A space opera landmark."));
                movieRepository.save(new Movie(527L, "Schindler's List (1993)", "Drama|War", "", "A historical drama about courage and survival."));
            }

            if (userRepository.count() == 0) {
                User user = userRepository.save(new User("demo", "demo@example.com", passwordEncoder.encode("demo12345")));
                movieRepository.findByExternalMovieId(1L).ifPresent(movie -> ratingRepository.save(new Rating(user, movie, 4.5)));
                movieRepository.findByExternalMovieId(260L).ifPresent(movie -> ratingRepository.save(new Rating(user, movie, 5.0)));
                movieRepository.findByExternalMovieId(296L).ifPresent(movie -> ratingRepository.save(new Rating(user, movie, 4.0)));
            }

            userRepository.findByUsername("demo")
                    .filter(user -> user.getPasswordHash() == null || user.getPasswordHash().isBlank())
                    .ifPresent(user -> {
                        user.setPasswordHash(passwordEncoder.encode("demo12345"));
                        userRepository.save(user);
                    });
        };
    }
}
