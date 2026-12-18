package br.com.siger.siger_api.service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import br.com.siger.siger_api.service.scheduling.AvailabilityIntersection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.siger.siger_api.dto.availability.AvailabilityBlockDTO;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.model.UserAvailability;
import br.com.siger.siger_api.repository.UserAvailabilityRepository;

@Service
public class UserAvailabilityService {

    @Autowired
    private UserAvailabilityRepository repository;

    @Transactional(readOnly = true)
    public List<UserAvailability> findByUser(Long userId) {
        return repository.findByUserIdOrderByDayOfWeekAscStartTimeAsc(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    public List<UserAvailability> replaceForUser(User user, List<AvailabilityBlockDTO> blocks) {
        validate(blocks);
        repository.deleteByUserId(user.getId());

        LocalDateTime now = LocalDateTime.now();
        List<UserAvailability> entities = blocks.stream()
            .map(b -> UserAvailability.builder()
                .user(user)
                .dayOfWeek(b.dayOfWeek())
                .startTime(b.startTime())
                .endTime(b.endTime())
                .createdAt(now)
                .updatedAt(now)
                .build())
            .toList();

        return repository.saveAll(entities);
    }

    private void validate(List<AvailabilityBlockDTO> blocks) {
        for (AvailabilityBlockDTO b : blocks) {
            if (!b.startTime().isBefore(b.endTime())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Horário de início deve ser anterior ao término");
            }
        }

        Map<DayOfWeek, List<AvailabilityBlockDTO>> byDay = blocks.stream()
            .collect(Collectors.groupingBy(AvailabilityBlockDTO::dayOfWeek));

        for (var entry : byDay.entrySet()) {
            List<AvailabilityBlockDTO> sorted = entry.getValue().stream()
                .sorted(Comparator.comparing(AvailabilityBlockDTO::startTime))
                .toList();
            for (int i = 1; i < sorted.size(); i++) {
                if (sorted.get(i).startTime().isBefore(sorted.get(i - 1).endTime())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Blocos sobrepostos em " + entry.getKey());
                }
            }
        }
    }

    public List<AvailabilityIntersection.TimeRange> findCommonAvailability(List<Long> userIds, DayOfWeek dayOfWeek) {
        List<List<AvailabilityIntersection.TimeRange>> participants = new ArrayList<>();

        for (Long userId : userIds) {
            List<UserAvailability> availabilities = repository.findByUserIdAndDayOfWeekOrderByStartTime(userId, dayOfWeek);

            List<AvailabilityIntersection.TimeRange> ranges = availabilities.stream()
                                                                .map(a ->
                                                                        new AvailabilityIntersection.TimeRange(
                                                                                a.getStartTime(),
                                                                                a.getEndTime()
                                                                        )
                                                                )
                                                                .toList();

            participants.add(ranges);
        }

        return AvailabilityIntersection.intersectAll(participants);
    }

    public AvailabilityIntersection.TimeRange findBestAvailability(List<AvailabilityIntersection.TimeRange> availableTimes) {
        return AvailabilityIntersection.findLongest(availableTimes);
    }
}
