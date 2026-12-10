using System.IO;
using AIVO.Desktop.Chat;
using AIVO.Desktop.Workspace;
using Microsoft.Win32;

namespace AIVO.Desktop;

public partial class MainWindow : System.Windows.Window
{
    private const string LocalAccountId = "windows-local-offline-profile";
    private readonly DpapiConversationHistoryStore _historyStore = new();
    private List<DesktopChatMessage> _messages = [];
    private string _conversationId = Guid.NewGuid().ToString("N");
    private long _createdAtEpochMillis = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();

    public MainWindow()
    {
        InitializeComponent();
    }

    private void AddMessage_Click(object sender, System.Windows.RoutedEventArgs e)
    {
        var content = MessageInput.Text.Trim();
        if (content.Length == 0) return;

        _messages.Add(new DesktopChatMessage(
            Guid.NewGuid().ToString("N"),
            "USER",
            content,
            DateTimeOffset.UtcNow.ToUnixTimeMilliseconds(),
            "en"));
        MessageInput.Clear();
        RenderMessages();
        StatusText.Text = "Message added. No AI response service is connected.";
    }

    private void NewConversation_Click(object sender, System.Windows.RoutedEventArgs e)
    {
        _conversationId = Guid.NewGuid().ToString("N");
        _createdAtEpochMillis = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
        _messages = [];
        RenderMessages();
        StatusText.Text = "New local conversation ready.";
    }

    private async void SaveConversation_Click(object sender, System.Windows.RoutedEventArgs e)
    {
        if (_messages.Count == 0)
        {
            StatusText.Text = "Add a message before saving.";
            return;
        }

        var snapshot = _messages.ToArray();
        var now = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
        var title = snapshot.FirstOrDefault(message => message.Role == "USER")?.Content;
        var summary = new DesktopConversationSummary(
            _conversationId,
            string.IsNullOrWhiteSpace(title) ? "AIVO conversation" : title[..Math.Min(60, title.Length)],
            _createdAtEpochMillis,
            now,
            DesktopConversationStatus.Active,
            snapshot.Length);

        try
        {
            StatusText.Text = "Saving encrypted conversation…";
            await Task.Run(() => _historyStore.Save(LocalAccountId, summary, snapshot));
            StatusText.Text = "Conversation encrypted and saved for this Windows user.";
        }
        catch (Exception error)
        {
            StatusText.Text = "Could not save encrypted history: " + error.Message;
        }
    }

    private async void LoadLatest_Click(object sender, System.Windows.RoutedEventArgs e)
    {
        try
        {
            StatusText.Text = "Loading encrypted conversation…";
            var latest = await Task.Run(() => _historyStore.List(LocalAccountId, 20).FirstOrDefault());
            if (latest is null)
            {
                StatusText.Text = "No saved conversations yet.";
                return;
            }

            var restored = await Task.Run(() => _historyStore.Find(LocalAccountId, latest.Id).ToArray());
            _conversationId = latest.Id;
            _createdAtEpochMillis = latest.CreatedAtEpochMillis;
            _messages = restored.ToList();
            RenderMessages();
            StatusText.Text = "Loaded: " + latest.Title;
        }
        catch (Exception error)
        {
            StatusText.Text = "Could not load encrypted history: " + error.Message;
        }
    }


    private async void DeleteConversation_Click(object sender, System.Windows.RoutedEventArgs e)
    {
        var confirmation = System.Windows.MessageBox.Show(
            "Delete the current saved conversation? This cannot be undone.",
            "AIVO — Delete conversation",
            System.Windows.MessageBoxButton.YesNo,
            System.Windows.MessageBoxImage.Warning);
        if (confirmation != System.Windows.MessageBoxResult.Yes) return;

        try
        {
            await Task.Run(() => _historyStore.Delete(LocalAccountId, _conversationId));
            _conversationId = Guid.NewGuid().ToString("N");
            _createdAtEpochMillis = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
            _messages = [];
            RenderMessages();
            StatusText.Text = "Saved conversation deleted.";
        }
        catch (Exception error)
        {
            StatusText.Text = "Could not delete encrypted history: " + error.Message;
        }
    }

    private void SystemInfo_Click(object sender, System.Windows.RoutedEventArgs e)
    {
        var info = WindowsDesktopCapabilities.ReadSystemSnapshot();
        SystemInfoText.Text = $"{info.MachineName} • {info.OperatingSystem} • OS {info.OperatingSystemArchitecture} • Process {info.ProcessArchitecture} • {info.Framework}";
        StatusText.Text = "System information displayed locally.";
    }

    private void LaunchNotepad_Click(object sender, System.Windows.RoutedEventArgs e) =>
        LaunchApproved("notepad");

    private void LaunchCalculator_Click(object sender, System.Windows.RoutedEventArgs e) =>
        LaunchApproved("calculator");

    private void LaunchApproved(string applicationId)
    {
        StatusText.Text = WindowsDesktopCapabilities.TryLaunchApprovedApplication(applicationId)
            ? $"Launched approved application: {applicationId}."
            : $"Could not launch approved application: {applicationId}.";
    }

    private void SelectFile_Click(object sender, System.Windows.RoutedEventArgs e)
    {
        var picker = new OpenFileDialog
        {
            CheckFileExists = true,
            Multiselect = false,
            Title = "Select a file for local metadata review"
        };
        if (picker.ShowDialog(this) != true) return;

        var file = new FileInfo(picker.FileName);
        SystemInfoText.Text = $"Selected locally: {file.Name} • {file.Length:N0} bytes • Modified {file.LastWriteTime}";
        StatusText.Text = "File metadata displayed only. Contents were not read or changed.";
    }

    private void RenderMessages()
    {
        MessagesList.ItemsSource = null;
        MessagesList.ItemsSource = _messages
            .TakeLast(50)
            .Select(message => (message.Role == "USER" ? "You: " : "AIVO: ") + message.Content)
            .ToArray();
    }
}
