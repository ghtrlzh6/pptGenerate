package com.ppt.application.knowledge;

import com.ppt.domain.model.KnowledgeDocument;
import com.ppt.domain.port.AsyncJobPort;
import com.ppt.domain.port.DocumentIndexingPort;
import com.ppt.domain.port.KnowledgeDocumentRepository;
import com.ppt.domain.port.TextExtractionPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 应用服务：知识文档管理（上传、触发索引、查询、删除）
 */
@Service
public class KnowledgeApplicationService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeApplicationService.class);

    private final KnowledgeDocumentRepository documentRepository;
    private final AsyncJobPort asyncJobPort;
    private final DocumentIndexingPort documentIndexingPort;
    private final TextExtractionPort textExtractionPort;

    public KnowledgeApplicationService(KnowledgeDocumentRepository documentRepository,
                                       AsyncJobPort asyncJobPort,
                                       @Lazy DocumentIndexingPort documentIndexingPort,
                                       TextExtractionPort textExtractionPort) {
        this.documentRepository = documentRepository;
        this.asyncJobPort = asyncJobPort;
        this.documentIndexingPort = documentIndexingPort;
        this.textExtractionPort = textExtractionPort;
    }

    /**
     * 上传文档：提取文本 → 保存元信息 → 触发异步索引任务
     *
     * @param fileName    文件名
     * @param fileBytes   文件字节数组
     * @param scope       GLOBAL | PROJECT
     * @param projectId   scope=PROJECT 时必填
     * @param description 文档描述（可选）
     * @return 新建文档的 docId
     * @throws IOException 文本提取失败时抛出
     */
    public String uploadDocument(String fileName, byte[] fileBytes,
                                 String scope, String projectId, String description) throws IOException {
        String originalText = textExtractionPort.extract(fileBytes, fileName);

        String docId = UUID.randomUUID().toString();
        String jobId = UUID.randomUUID().toString();

        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setDocId(docId);
        doc.setProjectId(projectId);
        doc.setScope(scope != null ? scope : "GLOBAL");
        doc.setFileName(fileName);
        doc.setSourceType("UPLOAD");
        doc.setDescription(description);
        doc.setOriginalText(originalText);
        doc.setCharCount(originalText != null ? originalText.length() : 0);
        doc.setChunkCount(0);
        doc.setEmbeddingModel("text-embedding-v3");
        doc.setEmbeddingStatus("PROCESSING");
        doc.setVectorCollection("ppt_global_knowledge");
        documentRepository.save(doc);
        log.info("[Knowledge] Document saved: docId={}, fileName={}", docId, fileName);

        asyncJobPort.createJob(jobId, "DOC_INDEX", projectId);
        log.info("[Knowledge] Async job created: jobId={}, docId={}", jobId, docId);

        Thread.ofVirtual().start(() -> {
            try {
                asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.RUNNING);
                documentIndexingPort.indexDocument(docId);
                asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.COMPLETED);
                log.info("[Knowledge] Indexing completed: docId={}", docId);
            } catch (Exception e) {
                log.error("[Knowledge] Indexing failed: docId={}", docId, e);
                asyncJobPort.markFailed(jobId, e.getMessage(), null);
            }
        });

        return docId;
    }

    /**
     * 查询文档详情
     */
    public Optional<KnowledgeDocument> getDocument(String docId) {
        return documentRepository.findByDocId(docId);
    }

    /**
     * 查询文档列表
     */
    public List<KnowledgeDocument> listDocuments(int page, int size, String scope, String projectId) {
        if (projectId != null && !projectId.isBlank()) {
            return documentRepository.findByProjectId(projectId);
        }
        if (scope != null && !scope.isBlank()) {
            return documentRepository.findByScope(scope);
        }
        return documentRepository.findAll(page * size, size);
    }

    /**
     * 重新触发文档索引（FAILED 或 PENDING 状态的文档）
     */
    public void retryIndexing(String docId) {
        KnowledgeDocument doc = documentRepository.findByDocId(docId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found: " + docId));
        String jobId = UUID.randomUUID().toString();
        documentRepository.updateEmbeddingStatus(docId, "PROCESSING", null);
        asyncJobPort.createJob(jobId, "DOC_INDEX_RETRY", doc.getProjectId());
        log.info("[Knowledge] Retry indexing: docId={}, jobId={}", docId, jobId);

        Thread.ofVirtual().start(() -> {
            try {
                asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.RUNNING);
                documentIndexingPort.indexDocument(docId);
                asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.COMPLETED);
                log.info("[Knowledge] Retry indexing completed: docId={}", docId);
            } catch (Exception e) {
                log.error("[Knowledge] Retry indexing failed: docId={}", docId, e);
                asyncJobPort.markFailed(jobId, e.getMessage(), null);
            }
        });
    }

    /**
     * 删除文档（软删除）
     */
    public void deleteDocument(String docId) {
        documentRepository.softDelete(docId);
        log.info("[Knowledge] Document deleted: docId={}", docId);
    }
}
