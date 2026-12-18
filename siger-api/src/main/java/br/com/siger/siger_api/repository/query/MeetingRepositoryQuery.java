package br.com.siger.siger_api.repository.query;

import br.com.siger.siger_api.filter.MeetingFilter;
import br.com.siger.siger_api.model.Meeting;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MeetingRepositoryQuery {

    public Page<Meeting> search(MeetingFilter filter, Pageable pageable);
}
