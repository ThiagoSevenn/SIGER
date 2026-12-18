package br.com.siger.siger_api.model;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import br.com.siger.siger_api.global.model.GenericBaseModel;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "tb_meeting_minutes", schema = "bd_siger")
public class MeetingMinutes extends GenericBaseModel<Long> {

    @NotNull
    @Size(max = 1000)
    @Column(name = "objectives")
    private String objectives;

    @NotNull
    @Size(max = 1000)
    @Column(name = "notes")
    private String notes;

    @NotNull
    @Size(max = 1000)
    @Column(name = "decision")
    private String decision;

    @Column(name = "ai_notes", columnDefinition = "text")
    private String aiNotes;

    @Column(name = "ai_decisions", columnDefinition = "text")
    private String aiDecisions;

    @Column(name = "ai_status", length = 20)
    private String aiStatus; // PROCESSING, DONE, FAILED

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ManyToOne
    @JoinColumn(name = "meeting_id")
    private Meeting meeting;

    @OneToMany(mappedBy = "meetingMinutes")
    @OrderBy("orderIndex ASC")
    private List<Topic> topics;

    @Column(name = "version")
    private Integer version;

    @Column(name = "is_current")
    private Boolean isCurrent;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
