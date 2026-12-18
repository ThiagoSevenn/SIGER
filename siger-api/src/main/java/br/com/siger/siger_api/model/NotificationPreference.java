package br.com.siger.siger_api.model;

import java.time.LocalDateTime;

import br.com.siger.siger_api.enums.EnumNotificationType;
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
@Table(name = "tb_notification_preference", schema = "bd_siger")
public class NotificationPreference extends GenericBaseModel<Long> {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private EnumNotificationType type;

    @NotNull
    @Column(name = "email_enabled")
    private Boolean emailEnabled;

    @NotNull
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
