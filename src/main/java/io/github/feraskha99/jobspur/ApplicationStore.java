package io.github.feraskha99.jobspur;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ApplicationStore {
    private final JdbcClient db;

    public ApplicationStore(JdbcClient db) {
        this.db = db;
    }

    public List<JobApplication> list() {
        return db.sql("SELECT * FROM applications ORDER BY updated_at DESC, company, title")
                .query(JobApplication.class).list();
    }

    public Optional<JobApplication> find(UUID id) {
        return db.sql("SELECT * FROM applications WHERE id = ?")
                .param(id).query(JobApplication.class).optional();
    }

    private MapSqlParameterSource parameters(UUID id, ApplicationDetails data) {
        return new MapSqlParameterSource("id", id)
                .addValue("company", data.company()).addValue("title", data.title())
                .addValue("location", data.location()).addValue("stage", data.stage().name())
                .addValue("appliedOn", data.appliedOn())
                .addValue("interviewAt", data.interviewAt() == null ? null : data.interviewAt().atOffset(ZoneOffset.UTC))
                .addValue("url", data.url()).addValue("notes", data.notes());
    }

    @Transactional
    public JobApplication create(ApplicationDetails data) {
        UUID id = UUID.randomUUID();
        db.sql("""
                INSERT INTO applications (id, company, title, location, stage, applied_on, interview_at, url, notes)
                VALUES (:id, :company, :title, :location, :stage, :appliedOn, :interviewAt, :url, :notes)
                """).paramSource(parameters(id, data)).update();
        return find(id).orElseThrow();
    }

    @Transactional
    public JobApplication replace(UUID id, long version, ApplicationDetails data) {
        int changed = db.sql("""
                UPDATE applications SET company = :company, title = :title, location = :location,
                    stage = :stage, applied_on = :appliedOn, interview_at = :interviewAt,
                    url = :url, notes = :notes, updated_at = CURRENT_TIMESTAMP, version = version + 1
                WHERE id = :id AND version = :version
                """).paramSource(parameters(id, data).addValue("version", version)).update();
        checkRevision(id, changed);
        return find(id).orElseThrow();
    }

    @Transactional
    public void delete(UUID id, long version) {
        int changed = db.sql("DELETE FROM applications WHERE id = ? AND version = ?")
                .params(id, version).update();
        checkRevision(id, changed);
    }

    // The write itself checks the revision. Only a failed write needs a second query.
    private void checkRevision(UUID id, int changed) {
        if (changed != 0) return;
        if (find(id).isEmpty()) throw new NotFound();
        throw new StaleRevision();
    }

    static class NotFound extends RuntimeException {}
    static class StaleRevision extends RuntimeException {}
}
