package br.com.siger.siger_api.model;

import java.time.LocalDateTime;

import br.com.siger.siger_api.enums.EnumReminderType;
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
@Table(name = "tb_meeting_reminder", schema = "bd_siger")
public class MeetingReminder extends GenericBaseModel<Long> {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "participant_id")
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Participant participant;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "reminder_type")
    private EnumReminderType reminderType;

    @NotNull
    @Column(name = "meeting_date")
    private LocalDateTime meetingDate;

    @NotNull
    @Column(name = "sent_at")
    private LocalDateTime sentAt;
}
