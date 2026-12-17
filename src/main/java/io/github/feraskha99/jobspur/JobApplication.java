package io.github.feraskha99.jobspur;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record JobApplication(
        UUID id, long version, String company, String title, String location, Stage stage,
        LocalDate appliedOn, Instant interviewAt, String url, String notes) {
}
