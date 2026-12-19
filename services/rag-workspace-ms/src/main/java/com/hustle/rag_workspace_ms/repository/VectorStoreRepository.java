package com.hustle.rag_workspace_ms.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustle.rag_workspace_ms.model.SearchResult;
import com.hustle.rag_workspace_ms.model.VectorStoreChunk;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.StringJoiner;

@Repository
@RequiredArgsConstructor
public class VectorStoreRepository {

    private final JdbcTemplate jdbcTemplate;
    private final EmbeddingModel embeddingModel;

    private final ObjectMapper objectMapper;

    public void saveChunk(UUID id, UUID workspaceId, String content, Map<String, Object> metadata, float[] vector) {
        try {
            String metadataJson = objectMapper.writeValueAsString(metadata);
            String sql = """
                        INSERT INTO vector_store (id, workspace_id, content, metadata, embedding)
                        VALUES (?, ?, ?, CAST(? AS jsonb), CAST(? AS vector))
                    """;
            jdbcTemplate.update(sql, id, workspaceId, content, metadataJson, vectorToString(vector));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize vector metadata", e);
        }
    }

    public List<VectorStoreChunk> findSimilar(String queryText, UUID workspaceId, int topK) {
        return searchSimilar(workspaceId, embeddingModel.embed(queryText), topK).stream()
                .map(result -> new VectorStoreChunk(
                        result.id(), result.content(), result.metadata(), 1 - result.score()))
                .toList();
    }

    private static final String MATCH_ACTIVE_DOCUMENT = """
            FROM vector_store v
            JOIN documents_meta d ON d.id::text = v.metadata->>'documentId'
                 AND d.workspace_id = v.workspace_id
            WHERE v.workspace_id = ? AND d.active IS TRUE AND d.status = 'PROCESSED'
            """;

    private static final String SELECT_MATCH = """
            SELECT v.id, v.content, v.metadata,
                1 - (v.embedding <=> CAST(? AS vector)) AS similarity_score
            """;

    private static final String ORDER_MATCH = """
            ORDER BY v.embedding <=> CAST(? AS vector), v.id
            LIMIT ?
            """;

    public List<SearchResult> searchSimilar(UUID workspaceId, float[] queryVector, int topK) {
        String vector = vectorToString(queryVector);
        return jdbcTemplate.query(SELECT_MATCH + MATCH_ACTIVE_DOCUMENT + ORDER_MATCH,
                searchResultRowMapper(), vector, workspaceId, vector, topK);
    }

    public List<SearchResult> searchSimilarByDocument(
            UUID workspaceId, UUID documentId, float[] queryVector, int topK
    ) {
        String vector = vectorToString(queryVector);
        return jdbcTemplate.query(SELECT_MATCH + MATCH_ACTIVE_DOCUMENT + "AND d.id = ?\n" + ORDER_MATCH,
                searchResultRowMapper(), vector, workspaceId, documentId, vector, topK);
    }

    private String vectorToString(float[] vector) {
        if (vector == null || vector.length == 0) {
            throw new IllegalArgumentException("An embedding is required");
        }
        StringJoiner values = new StringJoiner(",", "[", "]");
        for (float value : vector) {
            if (!Float.isFinite(value)) {
                throw new IllegalArgumentException("Embedding must contain only finite numbers");
            }
            values.add(Float.toString(value));
        }
        return values.toString();
    }

    private RowMapper<SearchResult> searchResultRowMapper() {
        return (ResultSet rs, int rowNum) -> {
            try {
                String metadataJson = rs.getString("metadata");
                if (metadataJson == null || metadataJson.isEmpty()) {
                    metadataJson = "{}";
                }

                @SuppressWarnings("unchecked")
                Map<String, Object> metadata = objectMapper.readValue(metadataJson, Map.class);

                double score = rs.getDouble("similarity_score");
                if (Double.isNaN(score) || Double.isInfinite(score)) {
                    score = 0.0;
                }

                return new SearchResult(
                        rs.getObject("id", UUID.class),
                        rs.getString("content"),
                        metadata,
                        score,
                        rowNum + 1
                );

            } catch (JsonProcessingException e) {
                throw new RuntimeException("Failed to parse meta " + e.getMessage(), e);
            } catch (SQLException e) {
                throw new RuntimeException("SQL error: " + e.getMessage(), e);
            }
        };
    }
}
