package com.example.btth2.service;

import com.example.btth2.entity.User;
import com.example.btth2.entity.UserAccount;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import com.example.btth2.repository.UserAccountRepository;
import com.example.btth2.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserRepository userRepository;
    private final UserAccountRepository userAccountRepository;

    public AccountService(UserRepository userRepository, UserAccountRepository userAccountRepository) {
        this.userRepository = userRepository;
        this.userAccountRepository = userAccountRepository;
    }

    public record CreateAccountRequest(
            @NotNull Long userId,
            @NotNull @PositiveOrZero Double balance
    ) {
    }

    public UserAccount createAccount(CreateAccountRequest request) {
        try {
            User user = userRepository.findById(request.userId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay user: " + request.userId()));
            userAccountRepository.findByUserId(request.userId()).ifPresent(account -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "User da co tai khoan thanh toan: " + request.userId());
            });

            UserAccount account = new UserAccount();
            account.setUser(user);
            account.setBalance(request.balance());
            UserAccount savedAccount = userAccountRepository.save(account);
            log.info("Tao account thanh cong: accountId={}, userId={}, balance={}",
                    savedAccount.getId(), request.userId(), savedAccount.getBalance());
            return savedAccount;
        } catch (ResponseStatusException exception) {
            log.warn("Loi nghiep vu khi tao account: userId={}, reason={}", request.userId(), exception.getReason());
            throw exception;
        } catch (DataAccessException exception) {
            log.error("Loi ket noi DB khi tao account: userId={}", request.userId(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi he thong khi tao account", exception);
        } catch (RuntimeException exception) {
            log.error("Loi he thong khi tao account: userId={}", request.userId(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi he thong khi tao account", exception);
        }
    }
}
