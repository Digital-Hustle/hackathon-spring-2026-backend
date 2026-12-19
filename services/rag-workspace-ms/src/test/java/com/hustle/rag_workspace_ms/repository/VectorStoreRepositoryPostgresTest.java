package com.hustle.rag_workspace_ms.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustle.rag_workspace_ms.model.SearchResult;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VectorStoreRepositoryPostgresTest {

    @Test
    void returnsOnlyActiveProcessedSourcesInTheRequestedWorkspace() {
        String url = System.getenv("OBCIDIAN_TEST_JDBC_URL");
        Assumptions.assumeTrue(url != null, "Set OBCIDIAN_TEST_JDBC_URL to an isolated local pgvector DB");
        SingleConnectionDataSource ds = new SingleConnectionDataSource(url,
                System.getenv("OBCIDIAN_TEST_DB_USER"), System.getenv("OBCIDIAN_TEST_DB_PASSWORD"), true);
        try {
            JdbcTemplate jdbc = new JdbcTemplate(ds);
            jdbc.execute("CREATE TEMP TABLE documents_meta (id uuid, workspace_id uuid, active boolean, status text)");
            jdbc.execute("CREATE TEMP TABLE vector_store (id uuid, workspace_id uuid, "
                    + "content text, metadata jsonb, embedding vector(3))");
            VectorStoreRepository vectors = new VectorStoreRepository(jdbc, null, new ObjectMapper());
            UUID workspace = UUID.randomUUID();
            UUID otherWorkspace = UUID.randomUUID();
            float[] similar = {1, 0, 0};
            UUID selectedDocument = store(jdbc, vectors, workspace, true, "PROCESSED", similar, "active");
            UUID inactive = store(jdbc, vectors, workspace, false, "PROCESSED", similar, "inactive");
            store(jdbc, vectors, workspace, true, "PENDING", similar, "pending");
            store(jdbc, vectors, otherWorkspace, true, "PROCESSED", similar, "elsewhere");
            vectors.saveChunk(UUID.randomUUID(), workspace, "inconsistent", Map.of("documentId", "invalid"), similar);

            assertEquals(List.of("active"), vectors.searchSimilar(workspace, similar, 10).stream()
                    .map(SearchResult::content).toList());
            assertEquals(1, vectors.searchSimilarByDocument(workspace, selectedDocument, similar, 10).size());
            assertEquals(List.of(), vectors.searchSimilarByDocument(workspace, inactive, similar, 10));
            assertThrows(IllegalArgumentException.class,
                    () -> vectors.searchSimilar(workspace, new float[]{Float.NaN, 0, 0}, 10));
        } finally {
            ds.destroy();
        }
    }

    private UUID store(JdbcTemplate jdbc, VectorStoreRepository vectors, UUID workspace,
                       boolean active, String status, float[] vector, String content) {
        UUID doc = UUID.randomUUID();
        jdbc.update("INSERT INTO documents_meta (id, workspace_id, active, status) VALUES (?, ?, ?, ?)",
                doc, workspace, active, status);
        vectors.saveChunk(UUID.randomUUID(), workspace, content, Map.of("documentId", doc.toString()), vector);
        return doc;
    }
}
