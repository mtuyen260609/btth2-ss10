package com.example.btth2.service;

import com.example.btth2.entity.Order;
import com.example.btth2.entity.User;
import com.example.btth2.repository.OrderRepository;
import com.example.btth2.repository.UserRepository;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public OrderService(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    public record CreateOrderRequest(
            @NotNull Long userId,
            @NotNull @Positive Double totalAmount
    ) {
    }

    public Order createOrder(CreateOrderRequest request) {
        try {
            User user = userRepository.findById(request.userId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay user: " + request.userId()));

            Order order = new Order();
            order.setUser(user);
            order.setTotalAmount(request.totalAmount());
            order.setStatus(Order.STATUS_PENDING);
            Order savedOrder = orderRepository.save(order);
            log.info("Tao order thanh cong: orderId={}, userId={}, totalAmount={}, status={}",
                    savedOrder.getId(), request.userId(), savedOrder.getTotalAmount(), savedOrder.getStatus());
            return savedOrder;
        } catch (ResponseStatusException exception) {
            log.warn("Loi nghiep vu khi tao order: userId={}, reason={}", request.userId(), exception.getReason());
            throw exception;
        } catch (DataAccessException exception) {
            log.error("Loi ket noi DB khi tao order: userId={}", request.userId(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi he thong khi tao order", exception);
        } catch (RuntimeException exception) {
            log.error("Loi he thong khi tao order: userId={}", request.userId(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi he thong khi tao order", exception);
        }
    }
}
