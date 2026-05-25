package com.example.btth2.service;

import com.example.btth2.entity.Order;
import com.example.btth2.entity.User;
import com.example.btth2.entity.UserAccount;
import com.example.btth2.repository.OrderRepository;
import com.example.btth2.repository.UserAccountRepository;
import com.example.btth2.repository.UserRepository;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final UserRepository userRepository;
    private final UserAccountRepository userAccountRepository;
    private final OrderRepository orderRepository;

    public PaymentService(
            UserRepository userRepository,
            UserAccountRepository userAccountRepository,
            OrderRepository orderRepository
    ) {
        this.userRepository = userRepository;
        this.userAccountRepository = userAccountRepository;
        this.orderRepository = orderRepository;
    }

    public record PaymentRequest(
            @NotNull Long orderId,
            @NotNull Long userId,
            @NotNull @Positive Double amount
    ) {
    }

    @Transactional
    public Order pay(PaymentRequest request) {
        try {
            if (Double.compare(request.amount(), 9999.0) == 0) {
                throw new RuntimeException("Đứt kết nối DB");
            }

            User user = userRepository.findById(request.userId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay user: " + request.userId()));
            Order order = orderRepository.findById(request.orderId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay order: " + request.orderId()));

            if (!order.getUser().getId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order khong thuoc ve user thanh toan");
            }
            if (Order.STATUS_PAID.equals(order.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Order da PAID, khong the thanh toan lai");
            }
            if (Double.compare(request.amount(), order.getTotalAmount()) != 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "So tien thanh toan khong khop tong gia tri order");
            }

            UserAccount account = userAccountRepository.findByUserId(request.userId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay account cua user: " + request.userId()));
            if (account.getBalance() < request.amount()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tai khoan khong du tien de thanh toan");
            }

            account.setBalance(account.getBalance() - request.amount());
            order.setStatus(Order.STATUS_PAID);
            userAccountRepository.save(account);
            Order paidOrder = orderRepository.save(order);

            log.info("Thanh toan thanh cong: orderId={}, userId={}, amount={}, balanceAfter={}, status={}",
                    paidOrder.getId(), request.userId(), request.amount(), account.getBalance(), paidOrder.getStatus());
            return paidOrder;
        } catch (ResponseStatusException exception) {
            log.warn("Loi nghiep vu khi thanh toan: orderId={}, userId={}, amount={}, reason={}",
                    request.orderId(), request.userId(), request.amount(), exception.getReason());
            throw exception;
        } catch (DataAccessException exception) {
            log.error("Loi ket noi DB khi thanh toan: orderId={}, userId={}, amount={}",
                    request.orderId(), request.userId(), request.amount(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi he thong khi thanh toan", exception);
        } catch (RuntimeException exception) {
            log.error("Loi he thong khi thanh toan: orderId={}, userId={}, amount={}",
                    request.orderId(), request.userId(), request.amount(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi he thong khi thanh toan", exception);
        }
    }
}
