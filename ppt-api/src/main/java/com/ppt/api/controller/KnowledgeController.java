package com.ppt.api.controller;

import com.ppt.api.dto.response.ApiResponse;
import com.ppt.api.dto.response.KnowledgeDocumentResponse;
import com.ppt.application.knowledge.KnowledgeApplicationService;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.KnowledgeDocument;
import com.ppt.domain.model.RetrievedChunk;
import com.ppt.domain.port.RetrievalPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 知识文档管理 REST Controller
 * Base path: /api/v1/knowledge
 */
@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeController.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "txt", "md", "markdown");

    private final KnowledgeApplicationService knowledgeService;

    @Lazy
    @Autowired
    private RetrievalPort retrievalPort;

    public KnowledgeController(KnowledgeApplicationService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    // ----------------------------------------------------------------
    // POST /knowledge/documents — 上传知识文档
    // ----------------------------------------------------------------

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadDocument(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "scope", defaultValue = "GLOBAL") String scope,
            @RequestParam(value = "projectId", required = false) String projectId,
            @RequestParam(value = "description", required = false) String description) throws Exception {

        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件名无效");
        }

        String ext = originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase()
                : "";

        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "不支持的文件类型: " + ext + "，仅支持: " + ALLOWED_EXTENSIONS);
        }

        String docId = knowledgeService.uploadDocument(
                originalFilename, file.getBytes(), scope, projectId, description);

        Map<String, Object> result = new HashMap<>();
        result.put("docId", docId);
        result.put("fileName", originalFilename);
        result.put("scope", scope);
        result.put("status", "PROCESSING");

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(result));
    }

    // ----------------------------------------------------------------
    // GET /knowledge/documents — 查询文档列表
    // ----------------------------------------------------------------

    @GetMapping("/documents")
    public ApiResponse<Map<String, Object>> listDocuments(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "scope", required = false) String scope,
            @RequestParam(value = "projectId", required = false) String projectId) {

        List<KnowledgeDocument> docs = knowledgeService.listDocuments(page, size, scope, projectId);
        List<KnowledgeDocumentResponse> items = docs.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("total", items.size());
        result.put("items", items);
        return ApiResponse.ok(result);
    }

    // ----------------------------------------------------------------
    // GET /knowledge/documents/{docId} — 文档详情
    // ----------------------------------------------------------------

    @GetMapping("/documents/{docId}")
    public ApiResponse<KnowledgeDocumentResponse> getDocument(@PathVariable("docId") String docId) {
        KnowledgeDocument doc = knowledgeService.getDocument(docId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
        return ApiResponse.ok(toResponse(doc));
    }

    // ----------------------------------------------------------------
    // DELETE /knowledge/documents/{docId} — 删除文档
    // ----------------------------------------------------------------

    @DeleteMapping("/documents/{docId}")
    public ApiResponse<Void> deleteDocument(@PathVariable("docId") String docId) {
        knowledgeService.deleteDocument(docId);
        return ApiResponse.ok(null);
    }

    // ----------------------------------------------------------------
    // POST /knowledge/documents/{docId}/retry — 重新触发索引
    // ----------------------------------------------------------------

    @PostMapping("/documents/{docId}/retry")
    public ApiResponse<Map<String, Object>> retryIndexing(@PathVariable("docId") String docId) {
        knowledgeService.retryIndexing(docId);
        Map<String, Object> result = new HashMap<>();
        result.put("docId", docId);
        result.put("status", "PROCESSING");
        return ApiResponse.ok(result);
    }

    // ----------------------------------------------------------------
    // POST /knowledge/search — 语义搜索（调试端点）
    // ----------------------------------------------------------------

    @PostMapping("/search")
    public ApiResponse<Map<String, Object>> search(@RequestBody Map<String, Object> body) {
        String query = (String) body.getOrDefault("query", "");
        if (query.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "query 不能为空");
        }
        int topK = body.containsKey("topK") ? (Integer) body.get("topK") : 5;
        float threshold = body.containsKey("similarityThreshold")
                ? ((Number) body.get("similarityThreshold")).floatValue()
                : 0.0f;

        List<RetrievedChunk> chunks = retrievalPort.retrieveSingleQuery(query, topK, threshold);

        List<Map<String, Object>> results = chunks.stream().map(c -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("chunkId", c.getChunkId());
            item.put("docId", c.getDocId());
            item.put("fileName", c.getFileName());
            item.put("chunkText", c.getChunkText());
            item.put("score", c.getScore());
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("results", results);
        return ApiResponse.ok(result);
    }

    // ----------------------------------------------------------------
    // Helper
    // ----------------------------------------------------------------

    private KnowledgeDocumentResponse toResponse(KnowledgeDocument doc) {
        KnowledgeDocumentResponse resp = new KnowledgeDocumentResponse();
        resp.setDocId(doc.getDocId());
        resp.setFileName(doc.getFileName());
        resp.setScope(doc.getScope());
        resp.setStatus(doc.getEmbeddingStatus());
        resp.setErrorMessage(doc.getEmbeddingError());
        resp.setChunkCount(doc.getChunkCount());
        resp.setCharCount(doc.getCharCount());
        resp.setEmbeddingModel(doc.getEmbeddingModel());
        resp.setDescription(doc.getDescription());
        resp.setProjectId(doc.getProjectId());
        resp.setCreatedAt(doc.getCreatedAt());
        return resp;
    }
}
