package apps.sarafrika.elimika.shared.storage.service.impl;

import apps.sarafrika.elimika.shared.storage.config.StorageProperties;
import apps.sarafrika.elimika.shared.storage.config.exception.StorageException;
import apps.sarafrika.elimika.shared.storage.config.exception.StorageFileNotFoundException;
import apps.sarafrika.elimika.shared.storage.service.StorageService;
import apps.sarafrika.elimika.shared.storage.util.StoragePathUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class FileSystemStorageServiceImpl implements StorageService {

    private final Path rootLocation;
    private final String tempFolder;

    @Autowired
    public FileSystemStorageServiceImpl(StorageProperties properties) {
        if (properties.getLocation().trim().isEmpty()) {
            throw new StorageException("Storage location is not configured.");
        }

        this.rootLocation = Path.of(properties.getLocation());
        this.tempFolder = properties.getFolders().getTemp();
    }

    @Override
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new StorageException("Failed to initialize storage.", e);
        }
    }

    @Override
    public String store(MultipartFile file) {
        try {
            if (file.isEmpty()) {
                throw new StorageException("Failed to store file. File is empty.");
            }

            String originalFilename = file.getOriginalFilename();

            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : "";

            String uniqueFileName = UUID.randomUUID() + extension;

            Path targetLocation = rootLocation.resolve(uniqueFileName).normalize().toAbsolutePath();

            if (!targetLocation.getParent().equals(rootLocation.toAbsolutePath())) {
                throw new StorageException("File is not stored in the configured location.");
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);

                return uniqueFileName;
            }
        } catch (IOException e) {
            throw new StorageException("Failed to store file.", e);
        }
    }

    @Override
    public String store(MultipartFile file, String folder) {
        try {
            if (file.isEmpty()) {
                throw new StorageException("Failed to store empty file.");
            }

            // Create folder if it doesn't exist
            Path folderPath = this.rootLocation.resolve(folder);
            if (!Files.exists(folderPath)) {
                Files.createDirectories(folderPath);
            }

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : "";
            String uniqueFilename = UUID.randomUUID() + extension;

            Path destinationFile = folderPath.resolve(uniqueFilename);

            if (!destinationFile.getParent().equals(folderPath.toAbsolutePath())) {
                throw new StorageException("Cannot store file outside target directory.");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return folder + "/" + uniqueFilename;

        } catch (IOException e) {
            throw new StorageException("Failed to store file in folder: " + folder, e);
        }
    }

    @Override
    public void write(String fileName, byte[] content) {
        Path target = resolveSafely(fileName);
        if (target == null) {
            throw new StorageException("Invalid file name: " + fileName);
        }
        try {
            Files.createDirectories(target.getParent());
            Path staging = Files.createTempFile(target.getParent(), ".write-", ".tmp");
            Files.write(staging, content);
            Files.move(staging, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new StorageException("Failed to write file: " + fileName, e);
        }
    }

    @Override
    public Resource load(String fileName) {
        try {
            Resource resource = getResource(fileName);

            if (resource.exists() && resource.isReadable()) {
                return resource;
            }

            throw new StorageFileNotFoundException("Could not read file: " + fileName);
        } catch (MalformedURLException e) {
            throw new StorageFileNotFoundException("Could not read file: " + fileName, e);
        }
    }

    @Override
    public boolean exists(String fileName) {
        Path path = resolveSafely(fileName);
        return path != null && Files.isRegularFile(path);
    }

    @Override
    public void delete(String fileName) {
        Path path = resolveSafely(fileName);
        if (path == null) {
            throw new StorageException("Invalid file name: " + fileName);
        }
        try {
            Files.deleteIfExists(path);
            pruneEmptyParents(path.getParent());
            deleteVariants(StoragePathUtils.normalizeRelativePath(fileName));
        } catch (IOException e) {
            throw new StorageException("Failed to delete file: " + fileName, e);
        }
    }

    @Override
    public String copy(String fileName) {
        Path source = resolveSafely(fileName);
        if (source == null) {
            throw new StorageException("Invalid file name: " + fileName);
        }
        if (!Files.isRegularFile(source)) {
            throw new StorageFileNotFoundException("Could not read file: " + fileName);
        }
        String name = source.getFileName().toString();
        String extension = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
        Path target = source.resolveSibling(UUID.randomUUID() + extension);
        try {
            Files.copy(source, target);
        } catch (IOException e) {
            throw new StorageException("Failed to copy file: " + fileName, e);
        }
        return rootLocation.toAbsolutePath().normalize().relativize(target).toString().replace('\\', '/');
    }

    /** Resized variants are public and immutable, so they must go with their original. */
    private void deleteVariants(String key) throws IOException {
        if (key.startsWith(StoragePathUtils.VARIANTS_FOLDER + "/")) {
            return;
        }
        for (int width : StoragePathUtils.VARIANT_WIDTHS) {
            for (String variantKey : StoragePathUtils.variantKeys(key, width)) {
                Path variant = resolveSafely(variantKey);
                if (variant != null && Files.deleteIfExists(variant)) {
                    pruneEmptyParents(variant.getParent());
                }
            }
        }
    }

    @Override
    public List<String> listAllKeys() {
        Path root = rootLocation.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                    .map(p -> root.relativize(p).toString().replace('\\', '/'))
                    .filter(key -> !key.startsWith(tempFolder + "/"))
                    .filter(key -> !key.startsWith(StoragePathUtils.VARIANTS_FOLDER + "/"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new StorageException("Failed to list storage contents.", e);
        }
    }

    /**
     * Resolves a relative key against the storage root, returning null when the key
     * is blank, contains traversal segments or escapes the root.
     */
    private Path resolveSafely(String fileName) {
        String normalized = StoragePathUtils.normalizeRelativePath(fileName);
        if (normalized == null || normalized.isEmpty() || normalized.contains("..")) {
            return null;
        }
        Path target = rootLocation.resolve(normalized).normalize().toAbsolutePath();
        if (!target.startsWith(rootLocation.toAbsolutePath().normalize())) {
            return null;
        }
        return target;
    }

    private void pruneEmptyParents(Path directory) throws IOException {
        Path root = rootLocation.toAbsolutePath().normalize();
        while (directory != null && directory.startsWith(root) && !directory.equals(root)) {
            try (Stream<Path> entries = Files.list(directory)) {
                if (entries.findAny().isPresent()) {
                    return;
                }
            } catch (IOException e) {
                return;
            }
            Files.deleteIfExists(directory);
            directory = directory.getParent();
        }
    }

    /**
     * Determines the MIME content type for a given file.
     * Uses multiple detection methods for comprehensive file type support.
     *
     * @param fileName The name of the file
     * @return The MIME content type string
     */
    @Override
    public String getContentType(String fileName) {
        String normalizedFileName = StoragePathUtils.normalizeRelativePath(fileName);

        if (normalizedFileName == null || normalizedFileName.isEmpty()) {
            return "application/octet-stream";
        }

        String contentType = "application/octet-stream";

        try {
            Path filePath = rootLocation.resolve(normalizedFileName).normalize().toAbsolutePath();

            if (Files.exists(filePath)) {
                String detectedType = Files.probeContentType(filePath);
                if (detectedType != null && !detectedType.isEmpty()) {
                    contentType = detectedType;
                } else {
                    contentType = getContentTypeByExtension(normalizedFileName);
                }
            } else {
                contentType = getContentTypeByExtension(normalizedFileName);
            }
        } catch (Exception e) {
            contentType = getContentTypeByExtension(normalizedFileName);
        }

        return contentType;
    }

    /**
     * Determines content type based on file extension.
     * Supports a wide range of file types including images, documents, audio, video, etc.
     */
    private String getContentTypeByExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "application/octet-stream";
        }

        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();

        return switch (extension) {
            // Images
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "svg" -> "image/svg+xml";
            case "bmp" -> "image/bmp";
            case "tiff", "tif" -> "image/tiff";
            case "ico" -> "image/x-icon";
            case "heic" -> "image/heic";
            case "heif" -> "image/heif";

            // Documents
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "txt" -> "text/plain";
            case "rtf" -> "application/rtf";
            case "odt" -> "application/vnd.oasis.opendocument.text";
            case "ods" -> "application/vnd.oasis.opendocument.spreadsheet";
            case "odp" -> "application/vnd.oasis.opendocument.presentation";

            // Web files
            case "html", "htm" -> "text/html";
            case "css" -> "text/css";
            case "js" -> "application/javascript";
            case "json" -> "application/json";
            case "xml" -> "application/xml";

            // Audio
            case "mp3" -> "audio/mpeg";
            case "wav" -> "audio/wav";
            case "ogg" -> "audio/ogg";
            case "flac" -> "audio/flac";
            case "aac" -> "audio/aac";
            case "m4a" -> "audio/mp4";

            // Video
            case "mp4" -> "video/mp4";
            case "avi" -> "video/x-msvideo";
            case "mov" -> "video/quicktime";
            case "wmv" -> "video/x-ms-wmv";
            case "flv" -> "video/x-flv";
            case "webm" -> "video/webm";
            case "mkv" -> "video/x-matroska";

            // Archives
            case "zip" -> "application/zip";
            case "rar" -> "application/vnd.rar";
            case "tar" -> "application/x-tar";
            case "gz" -> "application/gzip";
            case "7z" -> "application/x-7z-compressed";

            // Other common types
            case "csv" -> "text/csv";
            case "md" -> "text/markdown";
            case "log" -> "text/plain";

            default -> "application/octet-stream";
        };
    }

    /**
     * Gets the file extension from a filename.
     *
     * @param fileName The filename
     * @return The file extension (without the dot) or empty string if no extension
     */
    @Override
    public String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }

    /**
     * Checks if a file is an image based on its extension.
     *
     * @param fileName The filename to check
     * @return true if the file is an image, false otherwise
     */
    @Override
    public boolean isImage(String fileName) {
        String extension = getFileExtension(fileName);
        return switch (extension) {
            case "jpg", "jpeg", "png", "gif", "webp", "svg", "bmp", "tiff", "tif", "ico", "heic", "heif" -> true;
            default -> false;
        };
    }

    /**
     * Checks if a file is a document based on its extension.
     *
     * @param fileName The filename to check
     * @return true if the file is a document, false otherwise
     */
    @Override
    public boolean isDocument(String fileName) {
        String extension = getFileExtension(fileName);
        return switch (extension) {
            case "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "ods", "odp",
                 "zip", "rar", "tar", "gz", "7z" -> true;
            default -> false;
        };
    }

    /**
     * Checks if a file is a video based on its extension.
     *
     * @param fileName The filename to check
     * @return true if the file is a video, false otherwise
     */
    @Override
    public boolean isVideo(String fileName) {
        String extension = getFileExtension(fileName);
        return switch (extension) {
            case "mp4", "avi", "mov", "wmv", "flv", "webm", "mkv", "m4v", "3gp", "ogv" -> true;
            default -> false;
        };
    }

    /**
     * Checks if a file is an audio file based on its extension.
     *
     * @param fileName The filename to check
     * @return true if the file is an audio file, false otherwise
     */
    @Override
    public boolean isAudio(String fileName) {
        String extension = getFileExtension(fileName);
        return switch (extension) {
            case "mp3", "wav", "ogg", "flac", "aac", "m4a", "wma", "opus" -> true;
            default -> false;
        };
    }

    private Resource getResource(String fileName) throws MalformedURLException {
        String normalizedFileName = StoragePathUtils.normalizeRelativePath(fileName);

        if (normalizedFileName == null || normalizedFileName.isEmpty()) {
            throw new StorageFileNotFoundException("Invalid file name: " + fileName);
        }

        if (normalizedFileName.contains("..")) {
            throw new StorageFileNotFoundException("Invalid file name: " + fileName);
        }

        Path targetLocation = rootLocation.resolve(normalizedFileName).normalize().toAbsolutePath();

        if (!targetLocation.startsWith(rootLocation.toAbsolutePath())) {
            throw new StorageFileNotFoundException("File access denied: " + fileName);
        }

        return new UrlResource(targetLocation.toUri());
    }
}
