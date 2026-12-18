package br.com.siger.siger_api.repository;

import br.com.siger.siger_api.model.Task;
import br.com.siger.siger_api.repository.query.TaskRepositoryQuery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long>, TaskRepositoryQuery {

    List<Task> findAllTaskByMeetingId(Long meetingId);
}
