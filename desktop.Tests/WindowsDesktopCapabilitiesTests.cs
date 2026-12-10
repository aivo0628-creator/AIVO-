using Xunit;
using AIVO.Desktop.Workspace;

namespace AIVO.Desktop.Tests;

public sealed class WindowsDesktopCapabilitiesTests
{
    [Theory]
    [InlineData("notepad")]
    [InlineData("calculator")]
    [InlineData("explorer")]
    [InlineData("NOTEPAD")]
    public void OnlyExplicitlyApprovedApplicationsAreAccepted(string applicationId)
    {
        Assert.True(WindowsDesktopCapabilities.IsApprovedApplication(applicationId));
    }

    [Theory]
    [InlineData("powershell")]
    [InlineData("cmd")]
    [InlineData("unknown")]
    [InlineData("")]
    [InlineData(null)]
    public void ArbitraryExecutablesAreRejected(string? applicationId)
    {
        Assert.False(WindowsDesktopCapabilities.IsApprovedApplication(applicationId));
        Assert.False(WindowsDesktopCapabilities.TryLaunchApprovedApplication(applicationId));
    }

    [Fact]
    public void SystemSnapshotContainsRuntimeInformation()
    {
        var snapshot = WindowsDesktopCapabilities.ReadSystemSnapshot();
        Assert.False(string.IsNullOrWhiteSpace(snapshot.MachineName));
        Assert.False(string.IsNullOrWhiteSpace(snapshot.OperatingSystem));
        Assert.False(string.IsNullOrWhiteSpace(snapshot.OperatingSystemArchitecture));
        Assert.False(string.IsNullOrWhiteSpace(snapshot.ProcessArchitecture));
        Assert.False(string.IsNullOrWhiteSpace(snapshot.Framework));
    }
}
