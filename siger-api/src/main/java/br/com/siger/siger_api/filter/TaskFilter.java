package br.com.siger.siger_api.filter;

import lombok.Data;

@Data
public class TaskFilter {

    private Long id;
    private Long assignedUserId;
    private String title;
    private String status;
}
