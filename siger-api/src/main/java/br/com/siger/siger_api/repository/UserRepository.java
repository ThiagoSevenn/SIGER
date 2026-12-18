package br.com.siger.siger_api.repository;

import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.query.UserRepositoryQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.core.userdetails.UserDetails;

public interface UserRepository extends JpaRepository<User, Long>, UserRepositoryQuery {

    UserDetails findByEmail(String email);

}
