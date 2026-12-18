package br.com.siger.siger_api.filter;

import lombok.Data;

@Data
public class MeetingFilter {

    private Long id;
    private String title;
    private String status;
}
