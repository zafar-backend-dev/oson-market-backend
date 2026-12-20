package uz.osonmarket.analytics.dto.response;

import java.util.UUID;

public record AnalyticsChatStatisticsResponse(
    UUID productId,
    long uniqueSubjects,
    long uniqueSessions,
    long chatOpened,
    long chatClosed,
    long typingStarted,
    long typingStopped,
    long draftCleared,
    long draftAbandoned,
    long messagesSent,
    long messagesDeleted,
    long voiceSent,
    long attachmentsSent,
    long reactionsAdded,
    long productSupportClicks,
    long productSupportMessages
) {
}