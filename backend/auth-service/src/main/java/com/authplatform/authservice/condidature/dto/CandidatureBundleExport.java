package com.authplatform.authservice.condidature.dto;

/**
 * A ZIP containing the Excel candidate list and the PDF dossiers of the
 * candidates, together with the file name to use for the download.
 */
public record CandidatureBundleExport(String fileName, byte[] content) {
}
