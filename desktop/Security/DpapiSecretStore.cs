using System.IO;
using System.Security.Cryptography;
using System.Text.RegularExpressions;

namespace AIVO.Desktop.Security;

/// <summary>
/// Windows current-user DPAPI-backed secret storage.
/// Only DPAPI ciphertext is written to the per-user LocalApplicationData folder.
/// </summary>
public sealed class DpapiSecretStore
{
    private static readonly Regex AliasPattern = new(
        "^[a-z0-9][a-z0-9._-]{0,63}$",
        RegexOptions.CultureInvariant | RegexOptions.Compiled);

    private readonly string _rootDirectory;

    public DpapiSecretStore(string? rootDirectory = null)
    {
        _rootDirectory = rootDirectory ?? Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "AIVO",
            "secrets");
    }

    public byte[]? Read(string alias)
    {
        var path = GetPath(alias);
        if (!File.Exists(path))
        {
            return null;
        }

        var ciphertext = File.ReadAllBytes(path);
        return ProtectedData.Unprotect(ciphertext, optionalEntropy: null, DataProtectionScope.CurrentUser);
    }

    public void Write(string alias, byte[] secret)
    {
        ArgumentNullException.ThrowIfNull(secret);
        Directory.CreateDirectory(_rootDirectory);

        var path = GetPath(alias);
        var temporaryPath = path + "." + Guid.NewGuid().ToString("N") + ".tmp";
        var ciphertext = ProtectedData.Protect(secret, optionalEntropy: null, DataProtectionScope.CurrentUser);

        try
        {
            using (var stream = new FileStream(
                temporaryPath,
                FileMode.CreateNew,
                FileAccess.Write,
                FileShare.None,
                bufferSize: 4096,
                options: FileOptions.WriteThrough))
            {
                stream.Write(ciphertext);
                stream.Flush(flushToDisk: true);
            }

            File.Move(temporaryPath, path, overwrite: true);
        }
        finally
        {
            if (File.Exists(temporaryPath))
            {
                File.Delete(temporaryPath);
            }

            CryptographicOperations.ZeroMemory(ciphertext);
        }
    }

    public void Delete(string alias)
    {
        var path = GetPath(alias);
        if (File.Exists(path))
        {
            File.Delete(path);
        }
    }

    private string GetPath(string alias)
    {
        if (string.IsNullOrWhiteSpace(alias) || !AliasPattern.IsMatch(alias))
        {
            throw new ArgumentException("Secret alias must be 1–64 lowercase letters, digits, dots, underscores, or hyphens.", nameof(alias));
        }

        return Path.Combine(_rootDirectory, alias + ".dpapi");
    }
}
