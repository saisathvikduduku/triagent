package com.triagent.ingest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Loads the sample runbooks from src/main/resources/runbooks on first start,
 * so the app is usable right away. Skips loading if the vector store already has data.
 */
@Component
public class StartupIngestion implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupIngestion.class);

    private final IngestionService ingestionService;
    private final JdbcTemplate jdbcTemplate;
    private final boolean enabled;

    public StartupIngestion(IngestionService ingestionService,
                            JdbcTemplate jdbcTemplate,
                            @Value("${triagent.ingest-sample-runbooks:true}") boolean enabled) {
        this.ingestionService = ingestionService;
        this.jdbcTemplate = jdbcTemplate;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!enabled) {
            return;
        }
        Integer existing = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM vector_store", Integer.class);
        if (existing != null && existing > 0) {
            log.info("Vector store already has {} chunks - skipping sample runbooks", existing);
            return;
        }
        Resource[] runbooks = new PathMatchingResourcePatternResolver()
                .getResources("classpath:runbooks/*.md");
        for (Resource runbook : runbooks) {
            ingestionService.ingest(runbook, runbook.getFilename());
        }
        log.info("Loaded {} sample runbooks", runbooks.length);
    }
}
