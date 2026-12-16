package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureChoixResponse;
import com.authplatform.authservice.condidature.entity.FormationType;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Builds the .xlsx file containing the candidates who applied to one filière.
 * The list is meant to be worked on outside the platform by the professors.
 */
public final class CandidatureExcelExporter {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final String[] HEADERS = {
            "N°",
            "Nom",
            "Prénom",
            "Email",
            "Téléphone",
            "CIN / Passeport",
            "Diplôme",
            "Intitulé du diplôme",
            "Établissement",
            "Année d'obtention",
            "Moyenne 1ère année",
            "Moyenne 2ème année",
            "Ordre du vœu",
            "Type de formation",
            "Année universitaire",
            "Date de soumission",
            "Dossier joint"
    };

    private CandidatureExcelExporter() {
    }

    public static byte[] generate(
            List<AdminCandidatureResponse> candidatures,
            Long filiereId,
            String filiereName,
            FormationType formationType,
            String academicYear) {

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Candidats");

            CellStyle titleStyle = titleStyle(workbook);
            CellStyle subtitleStyle = subtitleStyle(workbook);
            CellStyle headerStyle = headerStyle(workbook);
            CellStyle cellStyle = bodyStyle(workbook);

            int lastColumn = HEADERS.length - 1;

            Row title = sheet.createRow(0);
            Cell titleCell = title.createCell(0);
            titleCell.setCellValue("Liste des candidats — " + filiereName);
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, lastColumn));

            Row subtitle = sheet.createRow(1);
            Cell subtitleCell = subtitle.createCell(0);
            subtitleCell.setCellValue(
                    "Filière : " + filiereName
                            + "   |   Formation : " + formationType.label()
                            + "   |   Année universitaire : " + academicYear);
            subtitleCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, lastColumn));

            sheet.createRow(2);

            Row header = sheet.createRow(3);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 4;
            int number = 1;

            for (AdminCandidatureResponse candidature : candidatures) {
                CandidatureChoixResponse choice = candidature.formations().stream()
                        .flatMap(formation -> formation.choix().stream())
                        .filter(c -> Objects.equals(c.filiereId(), filiereId))
                        .findFirst()
                        .orElse(null);

                if (choice == null) {
                    continue;
                }

                Row row = sheet.createRow(rowIndex++);
                int column = 0;

                setNumber(row.createCell(column++), cellStyle, number++);
                setText(row.createCell(column++), cellStyle, candidature.lastName());
                setText(row.createCell(column++), cellStyle, candidature.firstName());
                setText(row.createCell(column++), cellStyle, candidature.email());
                setText(row.createCell(column++), cellStyle, candidature.phone());
                setText(row.createCell(column++), cellStyle, candidature.cinOrPassport());
                setText(row.createCell(column++), cellStyle, enumName(candidature.diplomaType()));
                setText(row.createCell(column++), cellStyle, candidature.diplomaName());
                setText(row.createCell(column++), cellStyle, candidature.institution());
                setNumber(row.createCell(column++), cellStyle, candidature.graduationYear());
                setNumber(row.createCell(column++), cellStyle, candidature.firstYearGrade());
                setNumber(row.createCell(column++), cellStyle, candidature.secondYearGrade());
                setNumber(row.createCell(column++), cellStyle, choice.ordre());
                setText(row.createCell(column++), cellStyle, formationType.label());
                setText(row.createCell(column++), cellStyle, candidature.academicYear());
                setText(row.createCell(column++), cellStyle,
                        candidature.createdAt() != null
                                ? DATE_TIME_FORMATTER.format(candidature.createdAt())
                                : "");
                setText(row.createCell(column), cellStyle,
                        candidature.hasDocument()
                                ? documentFileName(candidature)
                                : "Aucun");
            }

            if (rowIndex > 4) {
                sheet.setAutoFilter(
                        new CellRangeAddress(3, rowIndex - 1, 0, lastColumn));
            }
            sheet.createFreezePane(0, 4);

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i), 30 * 256));
            }

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            workbook.write(output);
            return output.toByteArray();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Impossible de générer la liste des candidats au format Excel.",
                    exception);
        }
    }

    /**
     * Path of the PDF inside the Excel + PDF bundle. The Excel column shows
     * this path so the professor can match a row with its document directly.
     */
    public static String documentFileName(AdminCandidatureResponse candidature) {
        if (!candidature.hasDocument()) {
            return null;
        }
        return "dossiers/"
                + sanitize(candidature.lastName()) + "_"
                + sanitize(candidature.firstName()) + "_"
                + candidature.studentProfileId() + ".pdf";
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "candidat";
        }
        return value.replaceAll("[^\\p{L}\\p{N}_-]+", "_");
    }

    private static CellStyle titleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        style.setFont(font);
        return style;
    }

    private static CellStyle subtitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setItalic(true);
        style.setFont(font);
        return style;
    }

    private static CellStyle headerStyle(Workbook workbook) {
        CellStyle style = bodyStyle(workbook);
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private static CellStyle bodyStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private static void setText(Cell cell, CellStyle style, String value) {
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private static void setNumber(Cell cell, CellStyle style, Number value) {
        if (value == null) {
            setText(cell, style, "");
        } else {
            cell.setCellValue(value.doubleValue());
            cell.setCellStyle(style);
        }
    }

    private static String enumName(Enum<?> value) {
        return value == null ? "" : value.name();
    }
}
