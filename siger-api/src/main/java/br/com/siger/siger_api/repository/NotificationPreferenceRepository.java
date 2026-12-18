package br.com.siger.siger_api.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.model.NotificationPreference;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long> {

    List<NotificationPreference> findByUserId(Long userId);

    Optional<NotificationPreference> findByUserIdAndType(Long userId, EnumNotificationType type);

    // Para uso em lote pelos schedulers — evita N+1.
    @Query("SELECT p.user.id FROM NotificationPreference p WHERE p.type = :type AND p.emailEnabled = false AND p.user.id IN :userIds")
    Set<Long> findUserIdsWithEmailDisabled(@Param("type") EnumNotificationType type, @Param("userIds") Collection<Long> userIds);
}
