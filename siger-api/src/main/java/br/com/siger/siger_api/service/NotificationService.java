package br.com.siger.siger_api.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.NotificationRepository;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository repository;

    @Transactional(readOnly = true)
    public List<Notification> findByUser(User user) {
        return repository.findTop30ByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public long countUnread(User user) {
        return repository.countByUserIdAndReadAtIsNull(user.getId());
    }

    @Transactional
    public Notification markAsRead(Long id, User user) {
        Notification notification = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificação não encontrada"));

        if (!notification.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Notificação pertence a outro usuário");
        }

        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
            notification = repository.save(notification);
        }
        return notification;
    }

    @Transactional
    public int markAllAsRead(User user) {
        return repository.markAllAsRead(user.getId(), LocalDateTime.now());
    }
}
