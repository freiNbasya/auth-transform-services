package com.example.authapi.process;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ProcessService {

    private final DataApiClient dataApiClient;
    private final ProcessingLogRepository processingLogRepository;

    public ProcessService(DataApiClient dataApiClient, ProcessingLogRepository processingLogRepository) {
        this.dataApiClient = dataApiClient;
        this.processingLogRepository = processingLogRepository;
    }
    public String process(UUID userId, String text) {
        String output = dataApiClient.transform(text);
        processingLogRepository.save(new ProcessingLog(UUID.randomUUID(), userId, text, output, Instant.now()));
        return output;
    }
}
