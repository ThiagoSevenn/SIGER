package br.com.siger.siger_api.repository.impl;

import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.filter.MeetingFilter;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.repository.query.MeetingRepositoryQuery;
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

public class MeetingRepositoryImpl implements MeetingRepositoryQuery {

    @PersistenceContext
    private EntityManager manager;

    public PageImpl<Meeting> search(MeetingFilter filter, Pageable pageable) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Meeting> criteria = builder.createQuery(Meeting.class);
        Root<Meeting> root = criteria.from(Meeting.class);

        criteria.where(createRestrictions(filter, builder, root));
        criteria.orderBy(builder.asc(root.get("id")));

        TypedQuery<Meeting> query = manager.createQuery(criteria);
        addPaginationRestrictions(query, pageable);

        return new PageImpl<Meeting>(query.getResultList(), pageable, total(filter));
    }

    private Predicate[] createRestrictions(MeetingFilter filter, CriteriaBuilder builder, Root<Meeting> root) {

        List<Predicate> predicates = new ArrayList<>();

        if (filter.getId() != null) {
            predicates.add(builder.equal(root.get("id"), filter.getId()));
        }

        if (!ObjectUtils.isEmpty(filter.getTitle())) {
            predicates.add(builder.like(builder.lower(root.get("title")),
                    "%" + filter.getTitle().toLowerCase() + "%"));
        }

        if (!ObjectUtils.isEmpty(filter.getStatus())) {
            predicates.add(builder.equal(root.get("status"), EnumMeetingStatus.valueOf(filter.getStatus())));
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

    private Long total(MeetingFilter filter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<Meeting> root = criteria.from(Meeting.class);

        Predicate[] predicates = createRestrictions(filter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }
}
