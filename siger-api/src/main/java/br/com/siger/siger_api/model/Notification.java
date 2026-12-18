package br.com.siger.siger_api.model;

import java.time.LocalDateTime;

import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.global.model.GenericBaseModel;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
@Table(name = "tb_notification", schema = "bd_siger")
public class Notification extends GenericBaseModel<Long> {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    @ManyToOne
    @JoinColumn(name = "meeting_id")
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Meeting meeting;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private EnumNotificationType type;

    @NotNull
    @Size(max = 150)
    @Column(name = "title")
    private String title;

    @NotNull
    @Size(max = 500)
    @Column(name = "message")
    private String message;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @NotNull
    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
