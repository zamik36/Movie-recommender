package com.example.cinema.service;

import com.example.cinema.dto.AuthResponse;
import com.example.cinema.dto.AuthUserDto;
import com.example.cinema.dto.LoginRequest;
import com.example.cinema.dto.RegisterRequest;
import com.example.cinema.entity.User;
import com.example.cinema.repository.UserRepository;
import com.example.cinema.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("Пользователь с таким логином уже существует");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Пользователь с такой почтой уже существует");
        }
        User user = userRepository.save(new User(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password())
        ));
        return response(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.usernameOrEmail())
                .or(() -> userRepository.findByEmail(request.usernameOrEmail()))
                .orElseThrow(() -> new IllegalArgumentException("Неверный логин или пароль"));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Неверный логин или пароль");
        }
        return response(user);
    }

    public AuthUserDto currentUser(User user) {
        return AuthUserDto.from(user);
    }

    private AuthResponse response(User user) {
        return new AuthResponse(jwtService.generateToken(user), AuthUserDto.from(user));
    }
}
