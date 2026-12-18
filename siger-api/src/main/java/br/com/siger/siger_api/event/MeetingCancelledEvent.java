package br.com.siger.siger_api.event;

/**
 * Publicado por {@code MeetingService.cancel()} dentro da transação. Carrega apenas IDs:
 * o listener recarrega as entidades do banco depois do commit.
 */
public record MeetingCancelledEvent(Long meetingId, Long cancelledByUserId) {
}
