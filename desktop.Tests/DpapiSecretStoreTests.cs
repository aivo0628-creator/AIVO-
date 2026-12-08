using System.Text;
using AIVO.Desktop.Security;
using Xunit;

namespace AIVO.Desktop.Tests;

public sealed class DpapiSecretStoreTests
{
    [Fact]
    public void ProtectsAndRestoresSecretForCurrentUser()
    {
        var directory = Path.Combine(Path.GetTempPath(), "AIVO-DPAPI-tests", Guid.NewGuid().ToString("N"));
        var store = new DpapiSecretStore(directory);
        var alias = "test.oauth.refresh";
        var secret = Encoding.UTF8.GetBytes("aivo-test-secret-value");

        try
        {
            store.Write(alias, secret);

            var storedFile = Path.Combine(directory, alias + ".dpapi");
            Assert.True(File.Exists(storedFile));
            Assert.NotEqual(Convert.ToBase64String(secret), Convert.ToBase64String(File.ReadAllBytes(storedFile)));
            Assert.Equal(secret, store.Read(alias));

            store.Delete(alias);
            Assert.Null(store.Read(alias));
        }
        finally
        {
            if (Directory.Exists(directory))
            {
                Directory.Delete(directory, recursive: true);
            }
        }
    }

    [Theory]
    [InlineData("")]
    [InlineData("../escape")]
    [InlineData("UpperCase")]
    [InlineData("bad alias")]
    public void RejectsInvalidAliases(string alias)
    {
        var store = new DpapiSecretStore(Path.GetTempPath());
        Assert.Throws<ArgumentException>(() => store.Read(alias));
    }
}
