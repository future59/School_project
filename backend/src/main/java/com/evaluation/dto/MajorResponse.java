package com.evaluation.dto;

/** Major row for the UI. */
public class MajorResponse {

    private Long id;
    private String name;
    private String code;

    public MajorResponse(Long id, String name, String code) {
        this.id = id;
        this.name = name;
        this.code = code;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }
}
