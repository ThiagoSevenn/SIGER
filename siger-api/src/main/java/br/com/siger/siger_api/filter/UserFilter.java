package br.com.siger.siger_api.filter;

import lombok.Data;

@Data
public class UserFilter {

    private Long id;
    private String name;
    private String email;
    private String status;
    private String type;
}
