package com.farmalink.workforce.domain.port.out;

import com.farmalink.workforce.domain.model.ProcessedMessage;

public interface ProcessedMessageRepositoryPort {
    boolean existsByMessageId(String messageId);
    ProcessedMessage save(ProcessedMessage processedMessage);
}