package com.authplatform.authservice.condidature;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds the offline bundle professors download when they also need the
 * uploaded dossiers: the Excel list plus one PDF per candidate.
 */
public final class CandidatureBundleExporter {

    private CandidatureBundleExporter() {
    }

    public static byte[] generate(
            String excelFileName,
            byte[] excelContent,
            Map<String, byte[]> documents) {

        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(output)) {

            addEntry(zip, excelFileName, excelContent);

            Map<String, byte[]> uniqueDocuments = new LinkedHashMap<>();
            for (Map.Entry<String, byte[]> entry : documents.entrySet()) {
                byte[] data = entry.getValue();
                if (data != null && data.length > 0) {
                    uniqueDocuments.putIfAbsent(entry.getKey(), data);
                }
            }
            for (Map.Entry<String, byte[]> entry : uniqueDocuments.entrySet()) {
                addEntry(zip, entry.getKey(), entry.getValue());
            }

            zip.finish();
            return output.toByteArray();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Impossible de générer l'archive des candidats et des dossiers.",
                    exception);
        }
    }

    private static void addEntry(
            ZipOutputStream zip, String name, byte[] content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content);
        zip.closeEntry();
    }
}
