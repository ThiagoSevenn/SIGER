package br.com.siger.siger_api.repository.query;

import br.com.siger.siger_api.filter.ParticipantFilter;
import br.com.siger.siger_api.model.Participant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ParticipantRepositoryQuery {

    public Page<Participant> search(ParticipantFilter filter, Pageable pageable);
}
