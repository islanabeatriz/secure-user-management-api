package com.islanacarvalho.userhub.business;

import com.islanacarvalho.userhub.infrastructure.dto.request.CreateUserDTO;
import com.islanacarvalho.userhub.infrastructure.dto.request.UpdateUserDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.UserResponseDTO;
import com.islanacarvalho.userhub.infrastructure.entities.Role;
import com.islanacarvalho.userhub.infrastructure.entities.User;
import com.islanacarvalho.userhub.infrastructure.exception.EmailAlreadyRegisteredException;
import com.islanacarvalho.userhub.infrastructure.exception.UserNotFoundException;
import com.islanacarvalho.userhub.infrastructure.mapper.UserMapper;
import com.islanacarvalho.userhub.infrastructure.repository.BalanceTransactionRepository;
import com.islanacarvalho.userhub.infrastructure.repository.UserRepository;
import com.islanacarvalho.userhub.infrastructure.util.Emails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repository;
    private final BalanceTransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    /** Public registration: always creates a regular USER. */
    @Transactional
    public UserResponseDTO createUser(CreateUserDTO request) {
        return UserMapper.toResponseDTO(create(request.email(), request.password(), request.name(), Role.USER));
    }

    @Transactional
    public User create(String rawEmail, String rawPassword, String name, Role role) {
        String email = Emails.normalize(rawEmail);
        if (repository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException("Email already registered");
        }

        User user = User.builder()
                .email(email)
                .name(name.trim())
                .password(passwordEncoder.encode(rawPassword))
                .role(role)
                .build();

        // Flush now so a concurrent registration with the same email fails here
        // (unique constraint -> 409) instead of at commit time.
        return repository.saveAndFlush(user);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getUser(Long id) {
        return UserMapper.toResponseDTO(findUser(id));
    }

    @Transactional(readOnly = true)
    public Page<UserResponseDTO> listUsers(String email, Pageable pageable) {
        Page<User> page = email == null || email.isBlank()
                ? repository.findAll(pageable)
                : repository.findAllByEmail(Emails.normalize(email), pageable);
        return page.map(UserMapper::toResponseDTO);
    }

    @Transactional
    public UserResponseDTO updateUser(Long id, UpdateUserDTO request) {
        User user = findUser(id);

        if (request.email() != null) {
            String email = Emails.normalize(request.email());
            if (!email.equals(user.getEmail()) && repository.existsByEmailAndIdNot(email, id)) {
                throw new EmailAlreadyRegisteredException("Email already registered");
            }
            user.setEmail(email);
        }

        if (request.name() != null) {
            user.setName(request.name().trim());
        }

        if (request.password() != null) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }

        return UserMapper.toResponseDTO(repository.saveAndFlush(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = findUser(id);
        transactionRepository.deleteByUserId(id);
        repository.delete(user);
    }

    private User findUser(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }
}
