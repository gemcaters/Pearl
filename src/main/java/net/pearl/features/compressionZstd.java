package net.pearl.features;

import com.github.luben.zstd.Zstd;
import com.github.luben.zstd.ZstdInputStream;
import com.github.luben.zstd.ZstdOutputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

/**
 * Utility class providing Zstandard (Zstd) compression, decompression,
 * and TAR archive (.tar.zstd / .tar.zst) packaging and extraction.
 */
public class compressionZstd {

    public static final int DEFAULT_COMPRESSION_LEVEL = 3;

    private compressionZstd() {
    }

    // ==========================================
    // Basic Byte Array Compression & Decompression
    // ==========================================

    /**
     * Compresses the given byte array using default Zstandard compression level (3).
     */
    public static byte[] compress(byte[] src) {
        return compress(src, DEFAULT_COMPRESSION_LEVEL);
    }

    /**
     * Compresses the given byte array with a specified compression level.
     */
    public static byte[] compress(byte[] src, int level) {
        if (src == null) {
            return null;
        }
        return Zstd.compress(src, level);
    }

    /**
     * Decompresses the given compressed byte array with an explicit original uncompressed size.
     */
    public static byte[] decompress(byte[] compressed, int originalSize) {
        if (compressed == null) {
            return null;
        }
        return Zstd.decompress(compressed, originalSize);
    }

    /**
     * Decompresses the given compressed byte array by determining uncompressed size from the Zstd frame header.
     */
    public static byte[] decompress(byte[] compressed) {
        if (compressed == null) {
            return null;
        }
        long decompressedSize = Zstd.decompressedSize(compressed);
        if (decompressedSize > 0 && decompressedSize <= Integer.MAX_VALUE) {
            return Zstd.decompress(compressed, (int) decompressedSize);
        }

        // Fallback using stream decompression if size is not known in header or larger
        try (ByteArrayInputStream bais = new ByteArrayInputStream(compressed);
             ZstdInputStream zis = new ZstdInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            zis.transferTo(baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to decompress Zstandard data", e);
        }
    }

    // ==========================================
    // Stream Wrappers
    // ==========================================

    /**
     * Wraps an OutputStream with a ZstdOutputStream for streaming compression.
     */
    public static OutputStream wrapOutputStream(OutputStream out, int level) throws IOException {
        return new ZstdOutputStream(out, level);
    }

    /**
     * Wraps an OutputStream with a ZstdOutputStream for streaming compression using default level.
     */
    public static OutputStream wrapOutputStream(OutputStream out) throws IOException {
        return wrapOutputStream(out, DEFAULT_COMPRESSION_LEVEL);
    }

    /**
     * Wraps an InputStream with a ZstdInputStream for streaming decompression.
     */
    public static InputStream wrapInputStream(InputStream in) throws IOException {
        return new ZstdInputStream(in);
    }

    // ==========================================
    // .tar.zstd (Tar + Zstd) Compression & Extraction
    // ==========================================

    /**
     * Compresses a source file or directory into a .tar.zstd archive file using default compression level.
     *
     * @param sourcePath  path to the file or folder to archive
     * @param destination path to output .tar.zstd archive file
     */
    public static void createTarZstd(Path sourcePath, Path destination) throws IOException {
        createTarZstd(sourcePath, destination, DEFAULT_COMPRESSION_LEVEL);
    }

    /**
     * Compresses a source file or directory into a .tar.zstd archive file.
     *
     * @param sourcePath  path to the file or folder to archive
     * @param destination path to output .tar.zstd archive file
     * @param level       Zstd compression level
     */
    public static void createTarZstd(Path sourcePath, Path destination, int level) throws IOException {
        if (!Files.exists(sourcePath)) {
            throw new IOException("Source path does not exist: " + sourcePath);
        }

        Path parent = destination.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        try (OutputStream fos = Files.newOutputStream(destination);
             BufferedOutputStream bos = new BufferedOutputStream(fos);
             ZstdOutputStream zos = new ZstdOutputStream(bos, level);
             TarArchiveOutputStream tarOut = new TarArchiveOutputStream(zos)) {

            tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
            tarOut.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX);

            if (Files.isDirectory(sourcePath)) {
                try (Stream<Path> stream = Files.walk(sourcePath)) {
                    for (Path path : (Iterable<Path>) stream::iterator) {
                        if (path.equals(sourcePath)) {
                            continue;
                        }
                        String relativeName = sourcePath.relativize(path).toString().replace('\\', '/');
                        if (Files.isDirectory(path)) {
                            if (!relativeName.endsWith("/")) {
                                relativeName += "/";
                            }
                            TarArchiveEntry entry = new TarArchiveEntry(path.toFile(), relativeName);
                            tarOut.putArchiveEntry(entry);
                            tarOut.closeArchiveEntry();
                        } else {
                            TarArchiveEntry entry = new TarArchiveEntry(path.toFile(), relativeName);
                            tarOut.putArchiveEntry(entry);
                            Files.copy(path, tarOut);
                            tarOut.closeArchiveEntry();
                        }
                    }
                }
            } else {
                String entryName = sourcePath.getFileName().toString();
                TarArchiveEntry entry = new TarArchiveEntry(sourcePath.toFile(), entryName);
                tarOut.putArchiveEntry(entry);
                Files.copy(sourcePath, tarOut);
                tarOut.closeArchiveEntry();
            }

            tarOut.finish();
        }
    }

    /**
     * Extracts a .tar.zstd archive into the specified destination directory.
     *
     * @param archiveFile the .tar.zstd archive file
     * @param outputDir   the destination directory where files will be unpacked
     */
    public static void extractTarZstd(Path archiveFile, Path outputDir) throws IOException {
        if (!Files.exists(archiveFile)) {
            throw new IOException("Archive file does not exist: " + archiveFile);
        }

        if (!Files.exists(outputDir)) {
            Files.createDirectories(outputDir);
        }

        try (InputStream fis = Files.newInputStream(archiveFile);
             BufferedInputStream bis = new BufferedInputStream(fis);
             ZstdInputStream zis = new ZstdInputStream(bis);
             TarArchiveInputStream tarIn = new TarArchiveInputStream(zis)) {

            TarArchiveEntry entry;
            while ((entry = tarIn.getNextEntry()) != null) {
                Path targetPath = outputDir.resolve(entry.getName()).normalize();

                // Prevent Zip Slip / path traversal vulnerability
                if (!targetPath.startsWith(outputDir.normalize())) {
                    throw new IOException("Bad archive entry path traversal attempt: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(targetPath);
                } else {
                    Path parent = targetPath.getParent();
                    if (parent != null && !Files.exists(parent)) {
                        Files.createDirectories(parent);
                    }
                    Files.copy(tarIn, targetPath, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
