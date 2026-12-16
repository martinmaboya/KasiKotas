// src/main/java/kasiKotas/repository/OrderRepository.java
package kasiKotas.repository;

import kasiKotas.model.Order; // Import the Order entity
import kasiKotas.model.User;  // Import the User entity (for finding orders by user)
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for the Order entity.
 * Provides standard CRUD operations for Order entities.
 *
 * It extends JpaRepository, which automatically handles basic
 * database interactions for the 'orders' table.
 */
@Repository // Marks this interface as a Spring Data repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Custom query method: find all Orders by a specific User.
    // This leverages the Many-to-One relationship defined in the Order entity.
    List<Order> findByUser(User user);

        Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

        @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN FETCH o.orderItems oi " +
           "LEFT JOIN FETCH oi.product p " +
           "WHERE o.user.id = :userId " +
           "AND o.orderDate >= :since " +
           "AND o.totalAmount = :totalAmount " +
           "AND o.status <> 'CANCELLED'")
        List<Order> findRecentPotentialDuplicates(
            @Param("userId") Long userId,
            @Param("since") LocalDateTime since,
            @Param("totalAmount") Double totalAmount
        );

    // Optimized query to fetch orders with all related data in one query to avoid N+1 queries
    // Only fetch orders with valid orderDate to exclude legacy data
    @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN FETCH o.orderItems oi " +
           "LEFT JOIN FETCH oi.product p " +
           "WHERE o.user = :user AND o.orderDate IS NOT NULL " +
           "ORDER BY o.orderDate DESC")
    List<Order> findByUserWithOrderItemsAndProducts(@Param("user") User user);

    // Custom query method: find orders by status
    // List<Order> findByStatus(Order.OrderStatus status);

    // Custom query method: find orders by a user and a specific status
    // List<Order> findByUserAndStatus(User user, Order.OrderStatus status);

    // NEW: Query methods for scheduled delivery feature
    List<Order> findByScheduledDeliveryTimeBetweenAndStatus(
        LocalDateTime start, 
        LocalDateTime end, 
        Order.OrderStatus status
    );
    
    List<Order> findByScheduledDeliveryTimeIsNotNull();

    // Method to find all orders by orderDate between two LocalDateTime values for daily kota limit enforcement
    List<Order> findAllByOrderDateBetween(LocalDateTime start, LocalDateTime end);
    
    // Query to find orders with non-null orderDate within a date range (excludes legacy orders without timestamps)
    @Query("SELECT o FROM Order o WHERE o.orderDate IS NOT NULL AND o.orderDate >= :start AND o.orderDate < :end")
    List<Order> findAllByOrderDateBetweenExcludingNull(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // JOIN FETCH version: eagerly loads orderItems in the same query to avoid lazy-loading issues
    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.orderItems oi WHERE o.orderDate IS NOT NULL AND o.orderDate >= :start AND o.orderDate < :end")
    List<Order> findAllByOrderDateBetweenWithItems(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Count all order items quantity for a date range (most direct approach)
    @Query("SELECT COALESCE(SUM(oi.quantity), 0) FROM OrderItem oi JOIN oi.order o WHERE o.orderDate IS NOT NULL AND o.orderDate >= :start AND o.orderDate < :end AND o.status <> 'CANCELLED'")
    int sumKotasOrderedBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Count ALL order item quantities across all time (used for daily limit tracking)
    @Query("SELECT COALESCE(SUM(oi.quantity), 0) FROM OrderItem oi JOIN oi.order o WHERE o.status <> 'CANCELLED'")
    Long sumAllKotasOrdered();

    // Check if user has a completed order (DELIVERED or COLLECTED) containing a specific product
    @Query("SELECT COUNT(o) > 0 FROM Order o " +
           "JOIN o.orderItems oi " +
           "WHERE o.user.id = :userId " +
           "AND oi.product.id = :productId " +
           "AND (o.status = 'DELIVERED' OR o.status = 'COLLECTED')")
    boolean hasCompletedOrderWithProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    Optional<Order> findByOrderNumber(String orderNumber);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.orderItems oi WHERE o.guestPhone = :guestPhone AND o.orderDate >= :since AND o.totalAmount = :totalAmount AND o.status <> 'CANCELLED'")
    List<Order> findRecentPotentialDuplicatesByGuest(
        @Param("guestPhone") String guestPhone,
        @Param("since") java.time.LocalDateTime since,
        @Param("totalAmount") Double totalAmount
    );
}
