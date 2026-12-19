package com.hustle.rag_workspace_ms.service.domain.impl;

import com.hustle.rag_workspace_ms.factory.DocumentMetaFactory;
import com.hustle.rag_workspace_ms.factory.FileParserFactory;
import com.hustle.rag_workspace_ms.model.DocumentText;
import com.hustle.rag_workspace_ms.model.entity.DocumentMeta;
import com.hustle.rag_workspace_ms.service.domain.AsyncDocumentProcessor;
import com.hustle.rag_workspace_ms.service.domain.DocumentProcessing;
import com.hustle.rag_workspace_ms.service.entity.DocumentMetaService;
import com.hustle.rag_workspace_ms.service.entity.DocumentService;
import com.hustle.rag_workspace_ms.utils.FileParser;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

// TODO
//  написать ручку на получение всех workspace +
//  ручку Кире для аудио +
//  НЕ ЗАБЫТЬ сделать ручку на удаление документа(вектора, минио + мета инфа)
//  ручка на обновление состояния активности файла
//  чат прямо в этом микросе
//  подумать ещё с Киреной ручкой для генерации подкастов
//  точно ли я должен возвращать именно весь текст всех файлов
//  (+добить логику, чтоб работать только с активными файлами, тип где статус isActive)

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentProcessingImpl implements DocumentProcessing {

    private final DocumentMetaService documentMetaService;
    private final DocumentService documentService;
    private final AsyncDocumentProcessor asyncDocumentProcessor;
    private final FileParserFactory fileParserFactory;

    @Transactional
    @Override
    public DocumentMeta processUpload(UUID workspaceId, MultipartFile document) {
        DocumentMeta documentMeta = DocumentMetaFactory.newProcessingPhotoMetaInfo(workspaceId, document);
        DocumentMeta createdDocumentMeta = documentMetaService.create(documentMeta);

        String minioKey = storageKey(createdDocumentMeta);
        documentService.save(minioKey, document);
        // Request-backed multipart storage is only valid on the request thread.
        // Read the archived object only after its database metadata commits.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                asyncDocumentProcessor.processDocument(workspaceId, createdDocumentMeta, minioKey);
            }
        });

        return createdDocumentMeta;
    }

    @Override
    public List<DocumentText> getDocumentsContent(UUID workspaceId) {
        // TODO дописать, чтобы доставать просто по workspaceId
        List<DocumentMeta> documentsMeta = documentMetaService.getAllByOwnerId(workspaceId);
        Map<String, DocumentMeta> keyToDocumentMap = documentsMeta.stream()
                .collect(Collectors.toMap(
                        this::storageKey,
                        Function.identity()
                ));

        return keyToDocumentMap.entrySet().stream()
                .map(entry -> {
                    String minioKey = entry.getKey();
                    DocumentMeta documentMeta = entry.getValue();

                    return getDocumentText(minioKey, documentMeta);
                })
                .toList();
    }

    private String storageKey(DocumentMeta metadata) {
        return "%s.%s".formatted(metadata.getId(), metadata.getExtension().name().toLowerCase(Locale.ROOT));
    }

    private DocumentText getDocumentText(String minioKey, DocumentMeta documentMeta) {
        try (InputStream inputStream = documentService.downloadDocument(minioKey)) {
            FileParser parser = fileParserFactory.getParser(documentMeta.getContentType());
            String extractedText = parser.extractText(inputStream, documentMeta.getOriginalName());

            return DocumentText.builder()
                    .id(documentMeta.getId())
                    .content(extractedText)
                    .build();
        } catch (Exception exception) {
            throw new RuntimeException("Parsing failed for file: " + documentMeta.getOriginalName(), exception);
        }
    }
}
