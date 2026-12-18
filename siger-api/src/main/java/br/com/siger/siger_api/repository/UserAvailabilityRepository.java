package br.com.siger.siger_api.repository;

import java.time.DayOfWeek;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.siger.siger_api.model.UserAvailability;

public interface UserAvailabilityRepository extends JpaRepository<UserAvailability, Long> {

    List<UserAvailability> findByUserIdOrderByDayOfWeekAscStartTimeAsc(Long userId);

    void deleteByUserId(Long userId);

    List<UserAvailability> findByUserIdAndDayOfWeekOrderByStartTime(
            Long userId,
            DayOfWeek dayOfWeek
    );
}
