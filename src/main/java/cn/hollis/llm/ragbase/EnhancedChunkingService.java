package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.dao.ChunkStrategyDao;
import cn.hollis.llm.ragbase.dao.DocumentDao;
import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;
import cn.hollis.llm.ragbase.model.DocumentRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;

public class EnhancedChunkingService {

    private final ConnectionManager connectionManager;
    private final DocumentDao documentDao;
    private final ChunkStrategyDao chunkStrategyDao;
    private final StrategyBasedChunkingEngine chunkingEngine;

    public EnhancedChunkingService(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
        this.documentDao = new DocumentDao(connectionManager);
        this.chunkStrategyDao = new ChunkStrategyDao(connectionManager);
        this.chunkingEngine = new StrategyBasedChunkingEngine();
    }

    public int chunkDocument(long documentId, long strategyId) {
        DocumentRecord document = documentDao.findById(documentId);
        if (document == null) {
            throw new IllegalArgumentException("Document not found");
        }
        ChunkStrategyRecord strategy = chunkStrategyDao.findById(strategyId);
        if (strategy == null) {
            throw new IllegalArgumentException("Chunk strategy not found");
        }

        String content = readContent(document);
        List<String> chunks = chunkingEngine.split(content, strategy);
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("Document content is empty");
        }

        persistChunks(documentId, strategyId, chunks);
        return chunks.size();
    }

    private String readContent(DocumentRecord document) {
        if (document.content() != null && !document.content().isBlank()) {
            return document.content();
        }
        if (document.filePath() == null || document.filePath().isBlank()) {
            return "";
        }
        try {
            return Files.readString(Path.of(document.filePath()));
        } catch (IOException e) {
            throw new IllegalStateException("Read document file failed: " + document.filePath(), e);
        }
    }

    private void persistChunks(long documentId, long strategyId, List<String> chunks) {
        String deleteIndexSql = "DELETE FROM IndexStatus WHERE document_id = ?";
        String deleteChunkSql = "DELETE FROM DocumentChunks WHERE document_id = ?";
        String insertChunkSql = "INSERT INTO DocumentChunks(document_id, strategy_id, sequence_no, chunk_content, char_count) VALUES(?, ?, ?, ?, ?)";
        String insertIndexSql = "INSERT INTO IndexStatus(document_id, chunk_id, target_type, status, message) VALUES(?, ?, ?, ?, ?)";
        String updateDocumentSql = "UPDATE Documents SET status = ? WHERE id = ?";

        try (Connection connection = connectionManager.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement deleteIndex = connection.prepareStatement(deleteIndexSql);
                 PreparedStatement deleteChunk = connection.prepareStatement(deleteChunkSql);
                 PreparedStatement insertChunk = connection.prepareStatement(insertChunkSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement insertIndex = connection.prepareStatement(insertIndexSql);
                 PreparedStatement updateDocument = connection.prepareStatement(updateDocumentSql)) {
                deleteIndex.setLong(1, documentId);
                deleteIndex.executeUpdate();

                deleteChunk.setLong(1, documentId);
                deleteChunk.executeUpdate();

                int sequence = 1;
                for (String chunk : chunks) {
                    insertChunk.setLong(1, documentId);
                    insertChunk.setLong(2, strategyId);
                    insertChunk.setInt(3, sequence++);
                    insertChunk.setString(4, chunk);
                    insertChunk.setInt(5, chunk.length());
                    insertChunk.executeUpdate();

                    long chunkId;
                    try (ResultSet keys = insertChunk.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new IllegalStateException("Read generated chunk id failed");
                        }
                        chunkId = keys.getLong(1);
                    }

                    insertIndex.setLong(1, documentId);
                    insertIndex.setLong(2, chunkId);
                    insertIndex.setString(3, "CHUNK");
                    insertIndex.setString(4, "PENDING");
                    insertIndex.setString(5, "Chunk created, waiting for indexing");
                    insertIndex.executeUpdate();
                }

                insertIndex.setLong(1, documentId);
                insertIndex.setNull(2, Types.BIGINT);
                insertIndex.setString(3, "DOCUMENT");
                insertIndex.setString(4, "PENDING");
                insertIndex.setString(5, "Chunking completed, waiting for indexing");
                insertIndex.executeUpdate();

                updateDocument.setString(1, "CHUNKED");
                updateDocument.setLong(2, documentId);
                updateDocument.executeUpdate();

                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Chunk document failed", e);
        }
    }
}
