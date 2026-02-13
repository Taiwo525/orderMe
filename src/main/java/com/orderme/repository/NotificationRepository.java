package com.orderme.repository;

import com.orderme.model.Notification;
import com.orderme.model.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByStatusAndNextRetryAtBefore(NotificationStatus status, LocalDateTime time);

    List<Notification> findByStatus(NotificationStatus status);

    long countByStatus(NotificationStatus status);

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
}
