package com.velora.notificationservice.repository;

import com.velora.notificationservice.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findAllByOrderByCreatedAtDesc();
    List<Notification> findByRecipientPhoneOrderByCreatedAtDesc(String recipientPhone);
    long countByRecipientPhoneAndReadFlagFalse(String recipientPhone);
}
