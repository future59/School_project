package com.evaluation.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of the advisor's batch approve: a list of application ids. */
public class BatchReviewRequest {

    @NotEmpty(message = "Choose at least one application")
    private List<Long> ids;

    @Size(max = 500, message = "Comment: at most 500 characters")
    private String comment;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
