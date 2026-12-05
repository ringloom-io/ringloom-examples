// SPDX-License-Identifier: Apache-2.0
import java.net.URI
import java.security.MessageDigest
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/** Downloads a RingLoom broker release tarball, checks its pinned SHA-256 and unpacks it. */
abstract class DownloadRingloomBroker @Inject constructor(
    private val files: FileSystemOperations,
    private val archives: ArchiveOperations,
) : DefaultTask() {
    @get:Input abstract val version: Property<String>
    @get:Input abstract val sha256: Property<String>
    @get:OutputDirectory abstract val destination: DirectoryProperty

    @TaskAction
    fun download() {
        val os = System.getProperty("os.name").lowercase()
        val arch = System.getProperty("os.arch")
        check(os.contains("linux") && (arch == "amd64" || arch == "x86_64")) {
            "RingLoom ${version.get()} publishes a broker for Linux x86_64 only; this machine is $os/$arch."
        }
        val name = "ringloom-broker-${version.get()}-x86_64-linux.tar.gz"
        val url = "https://github.com/ringloom-io/ringloom/releases/download/v${version.get()}/$name"
        val archive = temporaryDir.resolve(name)
        URI(url).toURL().openStream().use { input -> archive.outputStream().use { input.copyTo(it) } }
        val actual = MessageDigest.getInstance("SHA-256").digest(archive.readBytes())
            .joinToString("") { "%02x".format(it) }
        check(actual == sha256.get()) { "Checksum mismatch for $url: expected ${sha256.get()}, got $actual" }
        files.sync {
            from(archives.tarTree(archive))
            into(destination)
        }
    }
}
