package br.com.siger.siger_api.dto.meeting;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record MeetingDayAndTimeDTO(
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime
) {
}
