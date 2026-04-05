package app.config;

import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class DatabaseIndexManagerIT extends IntegrationTestBase {

    @Test
    void index_creation_verification_and_optimization_execute() {
        assertDoesNotThrow(DatabaseIndexManager::createSearchIndexes);
        assertDoesNotThrow(DatabaseIndexManager::verifyIndexes);
        assertDoesNotThrow(DatabaseIndexManager::analyzeStatistics);
        assertDoesNotThrow(DatabaseIndexManager::optimizeDatabase);
    }
}
