package com.islanacarvalho.userhub.business;

import com.islanacarvalho.userhub.infrastructure.dto.request.CreateUserDTO;
import com.islanacarvalho.userhub.infrastructure.dto.request.UpdateUserDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.UserResponseDTO;
import com.islanacarvalho.userhub.infrastructure.entities.Role;
import com.islanacarvalho.userhub.infrastructure.entities.User;
import com.islanacarvalho.userhub.infrastructure.exception.EmailAlreadyRegisteredException;
import com.islanacarvalho.userhub.infrastructure.exception.UserNotFoundException;
import com.islanacarvalho.userhub.infrastructure.repository.BalanceTransactionRepository;
import com.islanacarvalho.userhub.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repository;
    @Mock
    private BalanceTransactionRepository transactionRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UserService service;

    @Test
    void createUser_normalizesEmailHashesPasswordAndAlwaysUsesUserRole() {
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed");
        when(repository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponseDTO result = service.createUser(new CreateUserDTO("  Ana@Example.COM ", "Secret123", " Ana "));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("ana@example.com");
        assertThat(saved.getValue().getName()).isEqualTo("Ana");
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
        assertThat(result.role()).isEqualTo(Role.USER);
    }

    @Test
    void createUser_duplicateEmailIgnoringCase_throws() {
        when(repository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(new CreateUserDTO("ANA@example.com", "Secret123", "Ana")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void updateUser_emailTakenByAnotherUser_throws() {
        when(repository.findById(1L)).thenReturn(Optional.of(user(1L, "ana@example.com")));
        when(repository.existsByEmailAndIdNot("bia@example.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateUser(1L, new UpdateUserDTO("Bia@Example.com", null, null)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void updateUser_sameEmailWithDifferentCase_isAllowed() {
        when(repository.findById(1L)).thenReturn(Optional.of(user(1L, "ana@example.com")));
        when(repository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponseDTO result = service.updateUser(1L, new UpdateUserDTO("ANA@example.com", null, null));

        assertThat(result.email()).isEqualTo("ana@example.com");
        verify(repository, never()).existsByEmailAndIdNot(any(), any());
    }

    @Test
    void updateUser_onlyChangesFieldsThatWereSent_andHashesPassword() {
        User existing = user(1L, "ana@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(passwordEncoder.encode("NewSecret123")).thenReturn("new-hash");
        when(repository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        service.updateUser(1L, new UpdateUserDTO(null, "NewSecret123", null));

        assertThat(existing.getEmail()).isEqualTo("ana@example.com");
        assertThat(existing.getName()).isEqualTo("Ana");
        assertThat(existing.getPassword()).isEqualTo("new-hash");
    }

    @Test
    void updateUser_notFound_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateUser(99L, new UpdateUserDTO(null, null, "X")))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void deleteUser_removesTransactionsAndUser() {
        User existing = user(1L, "ana@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.deleteUser(1L);

        verify(transactionRepository).deleteByUserId(1L);
        verify(repository).delete(existing);
    }

    @Test
    void deleteUser_notFound_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteUser(99L)).isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(transactionRepository);
    }

    private static User user(Long id, String email) {
        return User.builder().id(id).email(email).name("Ana").password("hash").build();
    }
}
