package br.com.siger.siger_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.siger.siger_api.model.MeetingOrganizerAlert;

public interface MeetingOrganizerAlertRepository extends JpaRepository<MeetingOrganizerAlert, Long> {
}
