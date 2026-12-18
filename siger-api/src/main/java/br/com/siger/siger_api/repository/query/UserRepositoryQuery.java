package br.com.siger.siger_api.repository.query;

import br.com.siger.siger_api.filter.UserFilter;
import br.com.siger.siger_api.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepositoryQuery {

    public Page<User> search(UserFilter filter, Pageable pageable);
}
