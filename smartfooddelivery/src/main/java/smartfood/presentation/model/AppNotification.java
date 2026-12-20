package smartfood.presentation.model;

import java.time.LocalDateTime;

/** One message produced by the order workflow or by the application. */
public final class AppNotification {

    private final long sequence;
    private final LocalDateTime time;
    private final RecipientType recipientType;
    private final int recipientId;
    private final String recipientName;
    private final int orderId;
    private final String message;

    public AppNotification(long sequence, LocalDateTime time, RecipientType recipientType,
            int recipientId, String recipientName, int orderId, String message) {
        this.sequence = sequence;
        this.time = time;
        this.recipientType = recipientType;
        this.recipientId = recipientId;
        this.recipientName = recipientName;
        this.orderId = orderId;
        this.message = message;
    }

    public long getSequence() {
        return sequence;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public RecipientType getRecipientType() {
        return recipientType;
    }

    public int getRecipientId() {
        return recipientId;
    }

    public String getRecipientName() {
        return recipientName;
    }

    /** @return the related order, or 0 when the message is not about an order */
    public int getOrderId() {
        return orderId;
    }

    public String getMessage() {
        return message;
    }
}
