package ma.upf.medicare.notification.service;

/** Contract supplied by the directory integration. Implementations must use verified contacts. */
public interface RecipientEmailResolver {
    String resolve(String recipientId);
}
