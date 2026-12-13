package com.farmalink.workforce.infrastructure.adapter.out.persistence;

import com.farmalink.workforce.domain.model.ProcessedMessage;
import com.farmalink.workforce.domain.port.out.ProcessedMessageRepositoryPort;
import java.util.Objects;

public class ProcessedMessagePersistenceAdapter implements ProcessedMessageRepositoryPort {

    private final SpringDataProcessedMessageRepository repository;

    public ProcessedMessagePersistenceAdapter(SpringDataProcessedMessageRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
    }

    @Override
    public boolean existsByMessageId(String messageId) {
        return repository.existsById(messageId);
    }

    @Override
    public ProcessedMessage save(ProcessedMessage processedMessage) {
        return repository.save(ProcessedMessageEntity.fromDomain(processedMessage)).toDomain();
    }
}