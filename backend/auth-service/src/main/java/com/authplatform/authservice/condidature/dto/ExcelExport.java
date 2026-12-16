package com.authplatform.authservice.condidature.dto;

/**
 * A generated Excel file together with the file name to use for the download.
 */
public record ExcelExport(String fileName, byte[] content) {
}
