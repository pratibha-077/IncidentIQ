package com.incidentiq.backend.service;

import com.incidentiq.backend.entity.Incident;
import com.incidentiq.backend.repository.IncidentRepository;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RcaService {

    private final IncidentRepository incidentRepository;
    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    @Value("${AI_CHAT_PROVIDER:ollama}")
private String aiChatProvider;
private String indexedSnapshot = "";
    public RcaService(
            IncidentRepository incidentRepository,
            VectorStore vectorStore,
            ChatClient.Builder chatClientBuilder) {
        this.incidentRepository = incidentRepository;
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.build();
    }

    public String analyzeIncident(Long incidentId) {
        Incident currentIncident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Incident not found with id: " + incidentId));
List<Incident> allIncidents = incidentRepository.findAll();

String currentIncidentText = incidentText(currentIncident);
String relatedCases;

if ("openai".equalsIgnoreCase(aiChatProvider)) {
    relatedCases = allIncidents.stream()
            .filter(incident -> !incident.getId().equals(incidentId))
            .limit(5)
            .map(this::incidentText)
            .collect(Collectors.joining("\n\n---\n\n"));
} else {
    String snapshot = allIncidents.stream()
            .map(this::incidentText)
            .collect(Collectors.joining("\n---\n"));

    if (!snapshot.equals(indexedSnapshot)) {
        List<Document> incidentDocuments = allIncidents.stream()
                .map(this::toDocument)
                .toList();

        List<String> documentIds = incidentDocuments.stream()
                .map(Document::getId)
                .toList();

        if (!documentIds.isEmpty()) {
            vectorStore.delete(documentIds);
            vectorStore.add(incidentDocuments);
        }

        indexedSnapshot = snapshot;
    }

    List<Document> similarIncidents = vectorStore.similaritySearch(
            SearchRequest.builder()
                    .query(currentIncidentText)
                    .topK(5)
                    .build());

    relatedCases = similarIncidents.stream()
            .filter(document -> !String.valueOf(
                    document.getMetadata().get("incidentId"))
                    .equals(String.valueOf(incidentId)))
            .map(Document::getText)
            .collect(Collectors.joining("\n\n---\n\n"));
}

if (relatedCases.isBlank()) {
    relatedCases = "No other incident records were found.";
}
       String prompt = """
        Analyze this incident using the incident details and provided incident history.
        Reply in at most 120 words using this format:
        Likely cause:
        Evidence:
        Next safe checks:
        Confidence:

        Say when evidence is insufficient. Do not invent facts
        or recommend destructive actions.

        Current incident:
        %s

        Incident history:
        %s
        """.formatted(currentIncidentText, relatedCases);

        return chatClient.prompt()
                .system("You are a careful Site Reliability Engineering incident analyst.")
                .user(prompt)
                .call()
                .content();
    }

    private Document toDocument(Incident incident) {
        String text = incidentText(incident);

        String documentId = UUID.nameUUIDFromBytes(
                ("incidentiq:" + incident.getId())
                        .getBytes(StandardCharsets.UTF_8))
                .toString();

        return new Document(
                documentId,
                text,
                Map.of("incidentId", String.valueOf(incident.getId())));
    }

    private String incidentText(Incident incident) {
        return """
                Incident ID: %s
                Title: %s
                Description: %s
                Affected service: %s
                Severity: %s
                Status: %s
                """.formatted(
                incident.getId(),
                valueOrMissing(incident.getTitle()),
                valueOrMissing(incident.getDescription()),
                valueOrMissing(incident.getAffectedService()),
                valueOrMissing(incident.getSeverity()),
                valueOrMissing(incident.getStatus()));
    }

    private String valueOrMissing(String value) {
        return value == null || value.isBlank() ? "Not provided" : value;
    }
}