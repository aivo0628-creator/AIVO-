using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using AIVO.Desktop.Security;

namespace AIVO.Desktop.Chat;

public enum DesktopConversationStatus
{
    Active,
    Archived
}

public sealed record DesktopChatMessage(
    string Id,
    string Role,
    string Content,
    long CreatedAtEpochMillis,
    string Locale);

public sealed record DesktopConversationSummary(
    string Id,
    string Title,
    long CreatedAtEpochMillis,
    long UpdatedAtEpochMillis,
    DesktopConversationStatus Status,
    int MessageCount);

/// <summary>
/// Per-current-Windows-user conversation persistence. Complete account history
/// is protected by DPAPI before it is written to disk.
/// </summary>
public sealed class DpapiConversationHistoryStore
{
    private const int MaxConversationsPerAccount = 500;
    private const int MaxMessagesPerConversation = 10_000;
    private const int MaxAccountPayloadBytes = 10 * 1024 * 1024;
    private static readonly JsonSerializerOptions JsonOptions = new(JsonSerializerDefaults.Web);
    private readonly DpapiSecretStore _storage;

    public DpapiConversationHistoryStore(string? rootDirectory = null)
    {
        var directory = rootDirectory ?? Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "AIVO",
            "chat-history");
        _storage = new DpapiSecretStore(directory);
    }

    public IReadOnlyList<DesktopConversationSummary> List(string accountId, int limit = 50)
    {
        if (limit is < 1 or > 200) throw new ArgumentOutOfRangeException(nameof(limit));
        return ReadAccount(accountId).Conversations
            .OrderByDescending(item => item.Summary.UpdatedAtEpochMillis)
            .Take(limit)
            .Select(item => item.Summary)
            .ToArray();
    }

    public IReadOnlyList<DesktopChatMessage> Find(string accountId, string conversationId)
    {
        ValidateIdentifier(conversationId, nameof(conversationId));
        return ReadAccount(accountId).Conversations
            .FirstOrDefault(item => item.Summary.Id == conversationId)?.Messages
            ?? Array.Empty<DesktopChatMessage>();
    }

    public IReadOnlyList<DesktopConversationSummary> Search(string accountId, string query, int limit = 50)
    {
        if (string.IsNullOrWhiteSpace(query)) return Array.Empty<DesktopConversationSummary>();
        if (limit is < 1 or > 200) throw new ArgumentOutOfRangeException(nameof(limit));
        return ReadAccount(accountId).Conversations
            .Where(item => item.Summary.Title.Contains(query.Trim(), StringComparison.OrdinalIgnoreCase)
                || item.Messages.Any(message => message.Content.Contains(query.Trim(), StringComparison.OrdinalIgnoreCase)))
            .OrderByDescending(item => item.Summary.UpdatedAtEpochMillis)
            .Take(limit)
            .Select(item => item.Summary)
            .ToArray();
    }

    public void Save(
        string accountId,
        DesktopConversationSummary summary,
        IReadOnlyList<DesktopChatMessage> messages)
    {
        ValidateIdentifier(accountId, nameof(accountId));
        ArgumentNullException.ThrowIfNull(summary);
        ArgumentNullException.ThrowIfNull(messages);
        ValidateIdentifier(summary.Id, nameof(summary.Id));
        if (string.IsNullOrWhiteSpace(summary.Title)) throw new ArgumentException("Conversation title is required.", nameof(summary));
        if (summary.CreatedAtEpochMillis < 0 || summary.UpdatedAtEpochMillis < summary.CreatedAtEpochMillis)
            throw new ArgumentException("Conversation timestamps are invalid.", nameof(summary));
        if (summary.MessageCount != messages.Count)
            throw new ArgumentException("Summary message count must match stored messages.", nameof(summary));
        if (messages.Count > MaxMessagesPerConversation)
            throw new ArgumentException("Conversation exceeds the local history message limit.", nameof(messages));
        if (messages.Any(message => string.IsNullOrWhiteSpace(message.Id)
            || message.Role is not ("USER" or "ASSISTANT" or "SYSTEM")
            || string.IsNullOrWhiteSpace(message.Content)
            || message.CreatedAtEpochMillis < 0
            || message.Locale is not ("en" or "ur" or "hi")))
            throw new ArgumentException("One or more messages are invalid.", nameof(messages));
        if (messages.Select(message => message.Id).Distinct(StringComparer.Ordinal).Count() != messages.Count)
            throw new ArgumentException("Message IDs must be unique within a conversation.", nameof(messages));

        var history = ReadAccount(accountId);
        var exists = history.Conversations.Any(item => item.Summary.Id == summary.Id);
        if (!exists && history.Conversations.Count >= MaxConversationsPerAccount)
            throw new InvalidOperationException("Account has reached the local conversation limit; delete a conversation before adding another.");

        var updated = history.Conversations
            .Where(item => item.Summary.Id != summary.Id)
            .Append(new StoredConversation(summary, messages.ToArray()))
            .OrderByDescending(item => item.Summary.UpdatedAtEpochMillis)
            .ToList();
        WriteAccount(accountId, new AccountHistory(updated));
    }

    public void Delete(string accountId, string conversationId)
    {
        ValidateIdentifier(conversationId, nameof(conversationId));
        var history = ReadAccount(accountId);
        var remaining = history.Conversations.Where(item => item.Summary.Id != conversationId).ToList();
        if (remaining.Count != history.Conversations.Count)
        {
            if (remaining.Count == 0) _storage.Delete(AliasFor(accountId));
            else WriteAccount(accountId, new AccountHistory(remaining));
        }
    }

    public string Export(string accountId, string conversationId)
    {
        ValidateIdentifier(conversationId, nameof(conversationId));
        var record = ReadAccount(accountId).Conversations
            .FirstOrDefault(item => item.Summary.Id == conversationId)
            ?? throw new KeyNotFoundException("Conversation was not found for this account.");
        return JsonSerializer.Serialize(record, JsonOptions);
    }

    private AccountHistory ReadAccount(string accountId)
    {
        ValidateIdentifier(accountId, nameof(accountId));
        var payload = _storage.Read(AliasFor(accountId));
        if (payload is null) return new AccountHistory([]);
        try
        {
            return JsonSerializer.Deserialize<AccountHistory>(payload, JsonOptions) ?? new AccountHistory([]);
        }
        catch (JsonException error)
        {
            throw new InvalidOperationException("Encrypted conversation history could not be decoded.", error);
        }
        finally
        {
            CryptographicOperations.ZeroMemory(payload);
        }
    }

    private void WriteAccount(string accountId, AccountHistory history)
    {
        var payload = JsonSerializer.SerializeToUtf8Bytes(history, JsonOptions);
        try
        {
            if (payload.Length > MaxAccountPayloadBytes)
                throw new InvalidOperationException("Account history exceeds the encrypted local storage size limit.");
            _storage.Write(AliasFor(accountId), payload);
        }
        finally
        {
            CryptographicOperations.ZeroMemory(payload);
        }
    }

    private static string AliasFor(string accountId)
    {
        ValidateIdentifier(accountId, nameof(accountId));
        var digest = SHA256.HashData(Encoding.UTF8.GetBytes(accountId));
        return "chat-history-" + Convert.ToHexString(digest.AsSpan(0, 16)).ToLowerInvariant();
    }

    private static void ValidateIdentifier(string value, string parameterName)
    {
        if (string.IsNullOrWhiteSpace(value) || value.Length > 256)
            throw new ArgumentException("Identifier must contain between 1 and 256 characters.", parameterName);
    }

    private sealed record AccountHistory(List<StoredConversation> Conversations);
    private sealed record StoredConversation(
        DesktopConversationSummary Summary,
        IReadOnlyList<DesktopChatMessage> Messages);
}
