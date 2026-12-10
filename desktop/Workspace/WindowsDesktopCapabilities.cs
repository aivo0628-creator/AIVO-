using System.Diagnostics;
using System.Runtime.InteropServices;

namespace AIVO.Desktop.Workspace;

public sealed record DesktopSystemSnapshot(
    string MachineName,
    string OperatingSystem,
    string OperatingSystemArchitecture,
    string ProcessArchitecture,
    string Framework);

public static class WindowsDesktopCapabilities
{
    private static readonly IReadOnlyDictionary<string, string> ApprovedApplications =
        new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase)
        {
            ["notepad"] = "notepad.exe",
            ["calculator"] = "calc.exe",
            ["explorer"] = "explorer.exe"
        };

    public static DesktopSystemSnapshot ReadSystemSnapshot() => new(
        Environment.MachineName,
        RuntimeInformation.OSDescription,
        RuntimeInformation.OSArchitecture.ToString(),
        RuntimeInformation.ProcessArchitecture.ToString(),
        RuntimeInformation.FrameworkDescription);

    public static IReadOnlyCollection<string> GetApprovedApplicationIds() =>
        ApprovedApplications.Keys.OrderBy(value => value, StringComparer.Ordinal).ToArray();

    public static bool IsApprovedApplication(string? applicationId) =>
        !string.IsNullOrWhiteSpace(applicationId) && ApprovedApplications.ContainsKey(applicationId);

    public static bool TryLaunchApprovedApplication(string? applicationId)
    {
        if (string.IsNullOrWhiteSpace(applicationId) ||
            !ApprovedApplications.TryGetValue(applicationId, out var executable))
            return false;

        try
        {
            Process.Start(new ProcessStartInfo { FileName = executable, UseShellExecute = false });
            return true;
        }
        catch (Exception error) when (error is InvalidOperationException or System.ComponentModel.Win32Exception)
        {
            return false;
        }
    }
}
