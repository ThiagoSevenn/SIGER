package br.com.siger.siger_api.repository.query;

import br.com.siger.siger_api.filter.TaskFilter;
import br.com.siger.siger_api.model.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TaskRepositoryQuery {

    public Page<Task> search(TaskFilter filter, Pageable pageable);
}
