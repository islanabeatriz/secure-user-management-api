package com.islanacarvalho.userhub.business;

import com.islanacarvalho.userhub.infrastructure.dto.request.LoginRequestDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.LoginResponseDTO;
import com.islanacarvalho.userhub.infrastructure.entities.User;
import com.islanacarvalho.userhub.infrastructure.exception.InvalidCredentialsException;
import com.islanacarvalho.userhub.infrastructure.repository.UserRepository;
import com.islanacarvalho.userhub.infrastructure.security.JwtService;
import com.islanacarvalho.userhub.infrastructure.util.Emails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** Used when the email does not exist, so the response time does not reveal which emails are registered. */
    private final String dummyHash;

    public AuthService(UserRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginRequestDTO request) {
        Optional<User> user = repository.findByEmail(Emails.normalize(request.email()));
        String hash = user.map(User::getPassword).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);

        if (user.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        return new LoginResponseDTO(
                jwtService.generateToken(user.get()),
                "Bearer",
                jwtService.getExpiration().toSeconds()
        );
    }
}
