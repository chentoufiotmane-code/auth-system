package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.entity.Candidature;
import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import com.authplatform.authservice.condidature.entity.FormationCandidature;
import com.authplatform.authservice.config.InstanceConfig;
import com.authplatform.authservice.student.StudentProfile;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * Builds the PDF "récépissé" that a candidate downloads once the choices have
 * been confirmed.
 */
public final class CandidatureReceiptPdfGenerator {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private CandidatureReceiptPdfGenerator() {
    }

    public static byte[] generate(Candidature candidature, InstanceConfig instanceConfig) {

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Document document = new Document();
        try {
            PdfWriter.getInstance(document, output);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 11);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 11);

            Paragraph title = new Paragraph("RÉCÉPISSÉ DE CANDIDATURE", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    instanceConfig.label() + " — Année universitaire "
                            + candidature.getAcademicYear(),
                    subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(6f);
            document.add(subtitle);

            Paragraph reference = new Paragraph(
                    "N° de candidature : " + candidature.getId(), subtitleFont);
            reference.setAlignment(Element.ALIGN_CENTER);
            reference.setSpacingAfter(20f);
            document.add(reference);

            // Candidate identity
            document.add(sectionTitle("Informations du candidat", sectionFont));

            StudentProfile student = candidature.getStudentProfile();
            PdfPTable identity = new PdfPTable(new float[]{1f, 2f});
            identity.setWidthPercentage(100);
            identity.setSpacingAfter(18f);

            addRow(identity, "Nom complet",
                    student != null ? fullName(student) : "—", labelFont, valueFont);
            addRow(identity, "Email",
                    student != null ? nullToDash(student.getEmail()) : "—", labelFont, valueFont);
            addRow(identity, "Téléphone",
                    student != null ? nullToDash(student.getPhone()) : "—", labelFont, valueFont);
            addRow(identity, "CIN / Passeport",
                    student != null ? nullToDash(student.getCinOrPassport()) : "—", labelFont, valueFont);
            addRow(identity, "Diplôme",
                    student != null && student.getDiplomaType() != null
                            ? student.getDiplomaType().name()
                            : "—",
                    labelFont, valueFont);
            addRow(identity, "Établissement",
                    student != null ? nullToDash(student.getInstitution()) : "—", labelFont, valueFont);
            document.add(identity);

            // Registration details
            document.add(sectionTitle("Détails de la candidature", sectionFont));

            LocalDateTime confirmedAt = candidature.getConfirmedAt() != null
                    ? candidature.getConfirmedAt()
                    : candidature.getCreatedAt();

            PdfPTable details = new PdfPTable(new float[]{1f, 2f});
            details.setWidthPercentage(100);
            details.setSpacingAfter(18f);

            addRow(details, "Formation", instanceConfig.label(), labelFont, valueFont);
            addRow(details, "Année universitaire",
                    nullToDash(candidature.getAcademicYear()), labelFont, valueFont);
            addRow(details, "Date de confirmation",
                    confirmedAt != null ? DATE_TIME_FORMATTER.format(confirmedAt) : "—",
                    labelFont, valueFont);
            addRow(details, "Statut", "Confirmée", labelFont, valueFont);
            document.add(details);

            // Chosen filieres, ordered by preference
            document.add(sectionTitle("Filières choisies (par ordre de préférence)", sectionFont));

            PdfPTable choices = new PdfPTable(new float[]{1f, 4f});
            choices.setWidthPercentage(100);
            choices.setSpacingAfter(22f);

            PdfPCell orderHeader = tableHeader("Choix", labelFont);
            PdfPCell filiereHeader = tableHeader("Filière", labelFont);
            choices.addCell(orderHeader);
            choices.addCell(filiereHeader);

            for (FormationCandidature formation : candidature.getFormations()) {
                List<CandidatureChoix> ordered = formation.getChoix().stream()
                        .sorted(Comparator.comparing(
                                CandidatureChoix::getOrdre,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList();

                for (CandidatureChoix choix : ordered) {
                    String rank = choix.getOrdre() != null
                            ? String.valueOf(choix.getOrdre())
                            : "—";
                    String name = choix.getFiliere() != null
                            ? choix.getFiliere().getName()
                            : "—";

                    choices.addCell(bodyCell(rank, valueFont, Element.ALIGN_CENTER));
                    choices.addCell(bodyCell(name, valueFont, Element.ALIGN_LEFT));
                }
            }
            document.add(choices);

            Paragraph note = new Paragraph(
                    "Ce récépissé atteste que la candidature a été confirmée. "
                            + "Les choix ci-dessus sont définitifs et ne peuvent plus être "
                            + "modifiés ni annulés.",
                    normalFont);
            note.setSpacingBefore(6f);
            document.add(note);

            document.close();
            return output.toByteArray();

        } catch (DocumentException exception) {
            throw new IllegalStateException(
                    "Impossible de générer le récépissé de candidature.", exception);
        }
    }

    private static Paragraph sectionTitle(String text, Font font) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setSpacingBefore(8f);
        paragraph.setSpacingAfter(10f);
        return paragraph;
    }

    private static void addRow(
            PdfPTable table,
            String label,
            String value,
            Font labelFont,
            Font valueFont) {

        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBackgroundColor(new java.awt.Color(238, 242, 255));
        labelCell.setPadding(7f);
        labelCell.setBorderColor(new java.awt.Color(226, 232, 240));

        PdfPCell valueCell = new PdfPCell(new Phrase(value, valueFont));
        valueCell.setPadding(7f);
        valueCell.setBorderColor(new java.awt.Color(226, 232, 240));

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private static PdfPCell tableHeader(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new java.awt.Color(224, 231, 255));
        cell.setPadding(7f);
        cell.setBorderColor(new java.awt.Color(226, 232, 240));
        return cell;
    }

    private static PdfPCell bodyCell(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(7f);
        cell.setHorizontalAlignment(alignment);
        cell.setBorderColor(new java.awt.Color(226, 232, 240));
        return cell;
    }

    private static String fullName(StudentProfile student) {
        String firstName = student.getFirstName() != null ? student.getFirstName() : "";
        String lastName = student.getLastName() != null ? student.getLastName() : "";
        String name = (firstName + " " + lastName).trim();
        return name.isEmpty() ? "—" : name;
    }

    private static String nullToDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }
}
