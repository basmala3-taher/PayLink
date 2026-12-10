package com.paylink.notifications;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationAttemptRepository
        extends JpaRepository<NotificationAttemptEntity, Integer> {

    List<NotificationAttemptEntity> findByNotificationIdOrderByAttemptNumberAsc(Integer notificationId);
}