package br.com.siger.siger_api.model;

import java.time.LocalDateTime;

import br.com.siger.siger_api.global.model.GenericBaseModel;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "tb_meeting_organizer_alert", schema = "bd_siger")
public class MeetingOrganizerAlert extends GenericBaseModel<Long> {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "meeting_id")
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Meeting meeting;

    @NotNull
    @Column(name = "meeting_date")
    private LocalDateTime meetingDate;

    @NotNull
    @Column(name = "sent_at")
    private LocalDateTime sentAt;
}
