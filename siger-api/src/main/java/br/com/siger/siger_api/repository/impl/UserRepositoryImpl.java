package br.com.siger.siger_api.repository.impl;

import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.filter.UserFilter;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.query.UserRepositoryQuery;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.util.ObjectUtils;

import java.util.ArrayList;
import java.util.List;

public class UserRepositoryImpl implements UserRepositoryQuery {

    @PersistenceContext
    private EntityManager manager;

    public PageImpl<User> search(UserFilter filter, Pageable pageable) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<User> criteria = builder.createQuery(User.class);
        Root<User> root = criteria.from(User.class);

        criteria.where(createRestrictions(filter, builder, root));
        criteria.orderBy(builder.asc(root.get("id")));

        TypedQuery<User> query = manager.createQuery(criteria);
        addPaginationRestrictions(query, pageable);

        return new PageImpl<User>(query.getResultList(), pageable, total(filter));
    }

    private Predicate[] createRestrictions(UserFilter filter, CriteriaBuilder builder, Root<User> root) {

        List<Predicate> predicates = new ArrayList<>();

        if (filter.getId() != null) {
            predicates.add(builder.equal(root.get("id"), filter.getId()));
        }

        if (!ObjectUtils.isEmpty(filter.getName())) {
            predicates.add(builder.like(builder.lower(root.get("name")),
                    "%" + filter.getName().toLowerCase() + "%"));
        }

        if (!ObjectUtils.isEmpty(filter.getEmail())) {
            predicates.add(builder.like(builder.lower(root.get("email")),
                    "%" + filter.getEmail().toLowerCase() + "%"));
        }

        if (!ObjectUtils.isEmpty(filter.getStatus())) {
            predicates.add(builder.equal(root.get("status"), EnumUserStatus.valueOf(filter.getStatus())));
        }

        if (!ObjectUtils.isEmpty(filter.getStatus())) {
            predicates.add(builder.equal(root.get("typé"), EnumUserType.valueOf(filter.getType())));
        }

        return predicates.toArray(new Predicate[predicates.size()]);
    }

    private void addPaginationRestrictions(TypedQuery<?> query, Pageable pageable) {
        int actualPage = pageable.getPageNumber();
        int totalRecordsPerPage = pageable.getPageSize();
        int firstRecordOfPage = actualPage * totalRecordsPerPage;

        query.setFirstResult(firstRecordOfPage);
        query.setMaxResults(totalRecordsPerPage);

    }

    private Long total(UserFilter filter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<User> root = criteria.from(User.class);

        Predicate[] predicates = createRestrictions(filter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }
}
