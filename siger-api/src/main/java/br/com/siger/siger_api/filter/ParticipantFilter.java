package br.com.siger.siger_api.filter;

import lombok.Data;

@Data
public class ParticipantFilter {

    private Long id;
    private Long userId;
    private Long meetingId;
    private String participation;
    private String role;
}
