package com.evaluation.dto;

import java.util.List;

/**
 * Summary of an Excel import: how many rows were applied and, for each
 * rejected row, a human-readable reason (the file itself is never changed).
 */
public class ImportResult {

    private int imported;
    private List<String> errors;

    public ImportResult(int imported, List<String> errors) {
        this.imported = imported;
        this.errors = errors;
    }

    public int getImported() {
        return imported;
    }

    public List<String> getErrors() {
        return errors;
    }
}
