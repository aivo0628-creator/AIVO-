using System.Text;
using AIVO.Desktop.Chat;
using Xunit;

namespace AIVO.Desktop.Tests;

public sealed class DpapiConversationHistoryStoreTests
{
    [Fact]
    public void PersistsEncryptedHistoryAndScopesItToAccount()
    {
        var directory = Path.Combine(Path.GetTempPath(), "AIVO-chat-tests", Guid.NewGuid().ToString("N"));
        var store = new DpapiConversationHistoryStore(directory);
        var suffix = Guid.NewGuid().ToString("N");
        var accountA = "account-a-" + suffix;
        var accountB = "account-b-" + suffix;
        var conversationId = "conversation-" + suffix;
        var privateText = "private-message-" + suffix;
        var summary = new DesktopConversationSummary(
            conversationId, "Private title " + suffix, 100, 200,
            DesktopConversationStatus.Active, 1);
        var messages = new[]
        {
            new DesktopChatMessage("message-" + suffix, "user", privateText, 150, "en")
        };

        try
        {
            store.Save(accountA, summary, messages);

            Assert.Equal(new[] { summary }, store.List(accountA));
            Assert.Equal(messages, store.Find(accountA, conversationId));
            Assert.Empty(store.List(accountB));
            Assert.Empty(store.Find(accountB, conversationId));
            Assert.Single(store.Search(accountA, privateText));
            Assert.Contains(privateText, store.Export(accountA, conversationId));

            var storedFiles = Directory.GetFiles(directory, "*.dpapi");
            Assert.Single(storedFiles);
            var ciphertext = File.ReadAllBytes(storedFiles[0]);
            var ciphertextText = Encoding.UTF8.GetString(ciphertext);
            Assert.False(ciphertextText.Contains(privateText, StringComparison.Ordinal));
            Assert.False(ciphertextText.Contains(summary.Title, StringComparison.Ordinal));
        }
        finally
        {
            if (Directory.Exists(directory)) Directory.Delete(directory, recursive: true);
        }
    }

    [Fact]
    public void RejectsInconsistentSummaryWithoutPersistingData()
    {
        var directory = Path.Combine(Path.GetTempPath(), "AIVO-chat-tests", Guid.NewGuid().ToString("N"));
        var store = new DpapiConversationHistoryStore(directory);
        var summary = new DesktopConversationSummary("conversation", "Title", 1, 2,
            DesktopConversationStatus.Active, 2);
        var messages = new[] { new DesktopChatMessage("message", "user", "hello", 1, "en") };

        try
        {
            Assert.Throws<ArgumentException>(() => store.Save("account", summary, messages));
            Assert.Empty(store.List("account"));
        }
        finally
        {
            if (Directory.Exists(directory)) Directory.Delete(directory, recursive: true);
        }
    }

    [Fact]
    public void DeletesConversationAndRemovesAccountCiphertextWhenEmpty()
    {
        var directory = Path.Combine(Path.GetTempPath(), "AIVO-chat-tests", Guid.NewGuid().ToString("N"));
        var store = new DpapiConversationHistoryStore(directory);
        var summary = new DesktopConversationSummary("conversation", "Title", 1, 2,
            DesktopConversationStatus.Active, 1);
        var messages = new[] { new DesktopChatMessage("message", "user", "hello", 1, "en") };

        try
        {
            store.Save("account", summary, messages);
            Assert.Single(Directory.GetFiles(directory, "*.dpapi"));
            store.Delete("account", summary.Id);
            Assert.Empty(store.List("account"));
            Assert.Empty(Directory.GetFiles(directory, "*.dpapi"));
        }
        finally
        {
            if (Directory.Exists(directory)) Directory.Delete(directory, recursive: true);
        }
    }
}
