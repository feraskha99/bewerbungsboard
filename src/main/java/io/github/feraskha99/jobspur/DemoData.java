package io.github.feraskha99.jobspur;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import static io.github.feraskha99.jobspur.Stage.*;

@Component
@Profile("demo")
class DemoData implements ApplicationRunner {
    private final ApplicationStore store;
    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    DemoData(ApplicationStore store) {
        this.store = store;
    }

    @Override
    public void run(ApplicationArguments args) {
        LocalDate today = LocalDate.now(BERLIN);
        add("Wellenkern", "Java Backend Developer", "Remote", SAVED, null, "Tech-Stack: Java, PostgreSQL");
        add("Kernstudio", "Werkstudent Fullstack", "Würzburg", SAVED, null, "");
        add("Orbitwerk", "Werkstudent Backend", "München · Hybrid", SAVED, null, "Projektportfolio ergänzen.");
        add("Formfeld", "Software Engineer", "Nürnberg", APPLIED, today.minusDays(8), "Nächste Woche nachfragen.");
        add("Blaupause", "Werkstudent Java", "Würzburg · Hybrid", APPLIED, today.minusDays(4), "");
        add("Pixelhafen", "Junior Backend Developer", "Remote", APPLIED, today.minusDays(2), "");
        store.create(new ApplicationDetails("Linienwerk", "Werkstudent Softwareentwicklung", "Frankfurt",
                INTERVIEW, today.minusDays(7), today.plusDays(5).atTime(14, 30).atZone(BERLIN).toInstant(),
                "", "Technisches Gespräch. REST-API und Datenmodell vorstellen."));
        store.create(new ApplicationDetails("Nordbogen", "Java Developer", "Würzburg",
                INTERVIEW, today.minusDays(10), today.plusDays(1).atTime(10, 0).atZone(BERLIN).toInstant(),
                "", "Videogespräch mit dem Backend-Team. Fragen zur Einarbeitung vorbereiten."));
        add("Taktform", "Werkstudent IT", "Schweinfurt", OFFER, today.minusDays(20), "Starttermin und Wochenstunden klären.");
        add("Wolkenpfad", "Webentwickler", "Berlin", CLOSED, today.minusDays(42), "Stelle bereits besetzt.");
    }

    private void add(String company, String title, String location, Stage stage, LocalDate applied, String notes) {
        store.create(new ApplicationDetails(company, title, location, stage, applied, null, "", notes));
    }
}
