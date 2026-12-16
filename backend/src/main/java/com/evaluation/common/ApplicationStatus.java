package com.evaluation.common;

/**
 * The five application statuses (design doc 02-workflows).
 * Using constants instead of raw strings everywhere prevents typos.
 */
public final class ApplicationStatus {

    public static final String PENDING_FIRST = "PENDING_FIRST";
    public static final String PENDING_SECOND = "PENDING_SECOND";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";
    public static final String RETURNED = "RETURNED";

    private ApplicationStatus() {
    }
}
