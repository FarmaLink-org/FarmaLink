package com.farmalink.consumption.domain.port.out;

import com.farmalink.consumption.domain.model.ProcessedMessage;

public interface ProcessedMessageRepositoryPort {
    boolean existsByMessageId(String messageId);
    ProcessedMessage save(ProcessedMessage processedMessage);
}