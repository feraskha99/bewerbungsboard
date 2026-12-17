package io.github.feraskha99.jobspur;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Only client-editable fields. Identity and revision are assigned by the server. */
public record ApplicationDetails(
        @NotBlank @Size(max = 100) String company,
        @NotBlank @Size(max = 120) String title,
        @Size(max = 100) String location,
        @NotNull Stage stage,
        LocalDate appliedOn,
        Instant interviewAt,
        @Size(max = 1024) String url,
        @Size(max = 3000) String notes) {

    public ApplicationDetails {
        company = trim(company);
        title = trim(title);
        location = trim(location);
        url = trim(url);
        notes = trim(notes);
        // Two timestamps within the same minute count as the same appointment.
        if (interviewAt != null) interviewAt = interviewAt.truncatedTo(ChronoUnit.MINUTES);
    }

    private static String trim(String value) {
        return value == null ? "" : value.strip();
    }

    @AssertTrue(message = "Nur für ein Gespräch muss ein Termin angegeben sein.")
    public boolean isInterviewConsistent() {
        return (stage == Stage.INTERVIEW) == (interviewAt != null);
    }

    @AssertTrue(message = "Bitte das Bewerbungsdatum prüfen.")
    public boolean isApplicationDateConsistent() {
        if (stage == Stage.SAVED) return appliedOn == null;
        return stage == Stage.CLOSED || appliedOn != null;
    }

    @AssertTrue(message = "Bitte einen vollständigen Link mit http:// oder https:// eingeben.")
    public boolean isUrlValid() {
        if (url.isEmpty()) return true;
        try {
            URI uri = URI.create(url);
            return uri.getHost() != null && uri.getUserInfo() == null
                    && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
