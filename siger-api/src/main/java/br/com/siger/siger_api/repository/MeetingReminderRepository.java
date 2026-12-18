package br.com.siger.siger_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.siger.siger_api.model.MeetingReminder;

public interface MeetingReminderRepository extends JpaRepository<MeetingReminder, Long> {
}
