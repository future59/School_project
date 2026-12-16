package com.evaluation.common;

/** A file read from disk, ready to be written to the HTTP response. */
public record DownloadFile(byte[] content, String originalName, String contentType) {
}
