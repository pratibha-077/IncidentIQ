package com.incidentiq.backend.controller;

import com.incidentiq.backend.entity.Incident;
import com.incidentiq.backend.entity.IncidentUpdate;
import com.incidentiq.backend.repository.IncidentRepository;
import com.incidentiq.backend.repository.IncidentUpdateRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/incidents")
@CrossOrigin(origins = "http://localhost:5173")
public class ClientChatController {

    private final IncidentRepository incidentRepository;
    private final IncidentUpdateRepository updateRepository;
    private final ChatClient chatClient;

    public ClientChatController(
            IncidentRepository incidentRepository,
            IncidentUpdateRepository updateRepository,
            ChatClient.Builder chatClientBuilder) {
        this.incidentRepository = incidentRepository;
        this.updateRepository = updateRepository;
        this.chatClient = chatClientBuilder.build();
    }

    @PostMapping("/{id}/client-chat")
    public Map<String, String> replyToClient(
            @PathVariable Long id,
            @Valid @RequestBody ChatRequest request) {

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Incident not found with id: " + id));

        List<IncidentUpdate> updates =
                updateRepository.findAllByIncidentIdOrderByCreatedAtDesc(id);

        String teamUpdates = updates.isEmpty()
                ? "No team progress updates have been recorded yet."
                : updates.stream()
                        .limit(5)
                        .map(update -> "- " + update.getCreatedAt()
                                + ": " + update.getMessage())
                        .collect(Collectors.joining("\n"));

        String incidentFacts = """
                Incident title: %s
                Incident description: %s
                Affected service: %s
                Current status: %s

                Public team updates, newest first:
                %s
                """.formatted(
                valueOrMissing(incident.getTitle()),
                valueOrMissing(incident.getDescription()),
                valueOrMissing(incident.getAffectedService()),
                valueOrMissing(incident.getStatus()),
                teamUpdates);

        List<Message> messages = new ArrayList<>();

        messages.add(new SystemMessage("""
                You are IncidentIQ, a friendly assistant chatting directly with a customer.

                Reply naturally to the customer's latest message. Keep replies warm,
                clear, and concise. Use the conversation so far; do not repeat an update
                unless it answers the customer's question.

                The incident record and public team updates below are your only sources
                of incident facts. You may explain or summarize a team update in your
                own words. Do not claim the team is investigating, checking logs, fixing
                something, or promising another update unless a recorded team update
                says so. Do not invent a cause, fix, advice, or ETA.

                If no team update answers the question, say the record does not contain
                that information yet. If asked to check a system directly, explain that
                you cannot access it yourself.

                Incident information:
                %s
                """.formatted(incidentFacts)));

        List<ChatTurn> history = request.history();

        if (history != null) {
            int firstTurn = Math.max(0, history.size() - 6);

            for (int i = firstTurn; i < history.size(); i++) {
                ChatTurn turn = history.get(i);

                if (turn.content() == null || turn.content().isBlank()) {
                    continue;
                }

                if ("user".equalsIgnoreCase(turn.role())) {
                    messages.add(new UserMessage(turn.content()));
                } else if ("assistant".equalsIgnoreCase(turn.role())) {
                    messages.add(new AssistantMessage(turn.content()));
                }
            }
        }

        messages.add(new UserMessage(request.message()));

        String reply = chatClient.prompt()
                .messages(messages)
                .call()
                .content();

        if (reply == null || reply.isBlank()) {
            reply = "I don't have enough information to answer that yet.";
        }

        return Map.of("reply", reply.trim());
    }

    private String valueOrMissing(String value) {
        return value == null || value.isBlank() ? "Not provided" : value;
    }

    public record ChatRequest(
            @NotBlank String message,
            List<ChatTurn> history) {
    }

    public record ChatTurn(String role, String content) {
    }
}