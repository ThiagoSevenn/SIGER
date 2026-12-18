package br.com.siger.siger_api.repository.impl;

import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumParticipantRole;
import br.com.siger.siger_api.filter.ParticipantFilter;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.repository.query.ParticipantRepositoryQuery;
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

public class ParticipantRepositoryImpl implements ParticipantRepositoryQuery {

    @PersistenceContext
    private EntityManager manager;

    public PageImpl<Participant> search(ParticipantFilter filter, Pageable pageable) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Participant> criteria = builder.createQuery(Participant.class);
        Root<Participant> root = criteria.from(Participant.class);

        criteria.where(createRestrictions(filter, builder, root));
        criteria.orderBy(builder.asc(root.get("id")));

        TypedQuery<Participant> query = manager.createQuery(criteria);
        addPaginationRestrictions(query, pageable);

        return new PageImpl<Participant>(query.getResultList(), pageable, total(filter));
    }

    private Predicate[] createRestrictions(ParticipantFilter filter, CriteriaBuilder builder, Root<Participant> root) {

        List<Predicate> predicates = new ArrayList<>();

        if (filter.getId() != null) {
            predicates.add(builder.equal(root.get("id"), filter.getId()));
        }

        if (filter.getUserId() != null) {
            predicates.add(builder.equal(root.get("userId"),filter.getUserId()));
        }

        if (filter.getMeetingId() != null) {
            predicates.add(builder.equal(root.get("userId"),filter.getMeetingId()));
        }

        if (!ObjectUtils.isEmpty(filter.getParticipation())) {
            predicates.add(builder.equal(root.get("participation"), EnumParticipantParticipation.valueOf(filter.getParticipation())));
        }

        if (!ObjectUtils.isEmpty(filter.getRole())) {
            predicates.add(builder.equal(root.get("role"), EnumParticipantRole.valueOf(filter.getRole())));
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

    private Long total(ParticipantFilter filter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<Participant> root = criteria.from(Participant.class);

        Predicate[] predicates = createRestrictions(filter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }
}
