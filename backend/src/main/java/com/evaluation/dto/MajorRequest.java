package com.evaluation.dto;

import jakarta.validation.constraints.NotBlank;

/** Create/update body for a major. */
public class MajorRequest {

    @NotBlank(message = "Major name is required")
    private String name;

    @NotBlank(message = "Major code is required")
    private String code;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
