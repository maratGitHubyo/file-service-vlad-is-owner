package ru.otp.fileservice.service.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.lang.NonNull;
import org.springframework.web.multipart.MultipartFile;
import ru.otp.fileservice.dto.StoredFileInfo;
import ru.otp.fileservice.dto.UploadResponse;
import ru.otp.fileservice.exception.FileNotFoundException;
import ru.otp.fileservice.exception.FileStorageException;
import ru.otp.fileservice.exception.UploadFailedException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Реализация {@link FileStorageService} поверх распределённой файловой системы (DFS).
 *
 * <p>Под «DFS» здесь понимается файловая система, доступная через путь в виде
 * смонтированного каталога (NFS, CephFS, HDFS‑mount и т.п.). Все операции
 * выполняются через {@link java.nio.file.Files} и работают в потоковом режиме,
 * без загрузки целого файла в память.</p>
 *
 * <p>Структура ключей: {@code subfolder/yyyy-MM-dd/id}</p>
 *
 * <p>Все ошибки ввода‑вывода маппируются на существующие исключения проекта:
 * {@link UploadFailedException}, {@link FileNotFoundException}, {@link FileStorageException}.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class DfsFileStorageService implements FileStorageService {

    /**
     * Корневая директория DFS, в которой хранятся все файлы.
     * Может указывать на смонтированный NFS/CephFS/HDFS каталог.
     */
    private final Path rootDirectory;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    @NonNull
    public UploadResponse storeFile(@NonNull MultipartFile file,
                                    @NonNull String subfolder) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        String id = StoragePaths.generateId();
        LocalDate today = LocalDate.now();
        String objectName = StoragePaths.objectName(subfolder, id, today);
        Path targetPath = resolveObjectName(objectName);

        createParentDirectories(targetPath);

        try (InputStream in = file.getInputStream();
             OutputStream out = Files.newOutputStream(
                     targetPath,
                     StandardOpenOption.CREATE_NEW,
                     StandardOpenOption.WRITE
             )) {
            // Потоковая передача без загрузки всего файла в память
            in.transferTo(out);
        } catch (IOException e) {
            throw new UploadFailedException(id, e);
        }

        long size = file.getSize();
        if (size <= 0) {
            try {
                size = Files.size(targetPath);
            } catch (IOException e) {
                log.warn("Failed to read file size from DFS for id={}", id, e);
            }
        }

        String originalFilename = file.getOriginalFilename();
        return new UploadResponse(id, originalFilename, size, subfolder);
    }

    @Override
    @NonNull
    public String saveOriginalFile(@NonNull MultipartFile file,
                                   @NonNull String subfolder,
                                   @NonNull String safeId) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        LocalDate today = LocalDate.now();
        String objectName = StoragePaths.objectName(subfolder, safeId, today);
        Path targetPath = resolveObjectName(objectName);

        createParentDirectories(targetPath);

        try (InputStream in = file.getInputStream();
             OutputStream out = Files.newOutputStream(
                     targetPath,
                     StandardOpenOption.CREATE_NEW,
                     StandardOpenOption.WRITE
             )) {
            in.transferTo(out);
        } catch (IOException e) {
            throw new UploadFailedException(safeId, e);
        }

        return safeId;
    }

    @Override
    @NonNull
    public InputStreamResource downloadFile(@NonNull String objectName) {
        Path path = resolveObjectName(objectName);

        if (!Files.exists(path)) {
            throw new FileNotFoundException(objectName);
        }

        try {
            InputStream in = Files.newInputStream(path, StandardOpenOption.READ);
            return new InputStreamResource(in);
        } catch (IOException e) {
            throw new FileNotFoundException(objectName, e);
        }
    }

    @Override
    @NonNull
    public InputStream getFileAsStream(@NonNull String fileId,
                                       @NonNull String subfolder) {
        Path subfolderRoot = rootDirectory.resolve(subfolder).normalize();

        if (!Files.exists(subfolderRoot)) {
            throw new FileNotFoundException(fileId);
        }

        try (Stream<Path> walk = Files.walk(subfolderRoot)) {
            Path result = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> fileId.equals(p.getFileName().toString()))
                    .findFirst()
                    .orElse(null);

            if (result == null) {
                throw new FileNotFoundException(fileId);
            }

            return Files.newInputStream(result, StandardOpenOption.READ);
        } catch (IOException e) {
            throw new FileNotFoundException(fileId, e);
        }
    }

    @Override
    public void saveFileFromBytes(@NonNull byte[] fileBytes,
                                  @NonNull String subfolder,
                                  @NonNull String safeId) {
        if (fileBytes.length == 0) {
            throw new IllegalArgumentException("fileBytes must not be empty");
        }

        LocalDate today = LocalDate.now();
        String objectName = StoragePaths.objectName(subfolder, safeId, today);
        Path targetPath = resolveObjectName(objectName);

        createParentDirectories(targetPath);

        try (OutputStream out = Files.newOutputStream(
                targetPath,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
        )) {
            out.write(fileBytes);
        } catch (IOException e) {
            throw new UploadFailedException(safeId, e);
        }
    }

    @Override
    @NonNull
    public List<StoredFileInfo> listFiles(@NonNull String subfolder) {
        Path subfolderRoot = rootDirectory.resolve(subfolder).normalize();

        if (!Files.exists(subfolderRoot)) {
            return List.of();
        }

        List<StoredFileInfo> result = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(subfolderRoot)) {
            walk
                    .filter(Files::isRegularFile)
                    .forEach(path -> {
                        String objectName = toObjectName(path);
                        String id = extractId(objectName);
                        long size = safeSize(path);
                        String uploadDate = extractDateFromObjectNameOrFs(path, objectName);
                        result.add(new StoredFileInfo(id, objectName, size, uploadDate));
                    });
        } catch (IOException e) {
            throw new FileStorageException("Failed to list files in DFS subfolder: " + subfolder, e);
        }

        return result;
    }

    @Override
    @NonNull
    public List<StoredFileInfo> listFilesByDate(@NonNull LocalDate uploadDate,
                                                @NonNull String subfolder) {
        String expectedDate = uploadDate.format(DATE_FMT);
        List<StoredFileInfo> all = listFiles(subfolder);
        List<StoredFileInfo> filtered = new ArrayList<>();
        for (StoredFileInfo info : all) {
            if (expectedDate.equals(info.uploadDate())) {
                filtered.add(info);
            }
        }
        return filtered;
    }

    @Override
    @NonNull
    public List<StoredFileInfo> searchByName(@NonNull String namePart,
                                             @NonNull String subfolder) {
        String needle = namePart.toLowerCase(Locale.ROOT);
        List<StoredFileInfo> all = listFiles(subfolder);
        List<StoredFileInfo> filtered = new ArrayList<>();
        for (StoredFileInfo info : all) {
            if (info.objectName().toLowerCase(Locale.ROOT).contains(needle)) {
                filtered.add(info);
            }
        }
        return filtered;
    }

    // --- Вспомогательные методы ---

    private void createParentDirectories(Path targetPath) {
        try {
            Path parent = targetPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new FileStorageException("Failed to create DFS directories for path: " + targetPath, e);
        }
    }

    private Path resolveObjectName(String objectName) {
        String normalized = objectName.replace("\\", "/");
        String[] segments = normalized.split("/");
        return rootDirectory.resolve(Path.of("", segments)).normalize();
    }

    private String toObjectName(Path path) {
        Path relative = rootDirectory.relativize(path.normalize());
        String objectName = relative.toString();
        return objectName.replace("\\", "/");
    }

    private String extractId(String objectName) {
        int idx = objectName.lastIndexOf('/');
        return idx >= 0 ? objectName.substring(idx + 1) : objectName;
    }

    private long safeSize(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            log.warn("Failed to read file size for path={}", path, e);
            return 0L;
        }
    }

    private String extractDateFromObjectNameOrFs(Path path, String objectName) {
        // Ожидаемый формат objectName: subfolder/yyyy-MM-dd/id
        String[] parts = objectName.split("/");
        if (parts.length >= 3) {
            String candidate = parts[1];
            try {
                LocalDate parsed = LocalDate.parse(candidate, DATE_FMT);
                return parsed.format(DATE_FMT);
            } catch (Exception ignored) {
                // fallback ниже
            }
        }

        try {
            return Files.getLastModifiedTime(path)
                    .toInstant()
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                    .format(DATE_FMT);
        } catch (IOException e) {
            log.warn("Failed to read lastModifiedTime for path={}", path, e);
            return LocalDate.now().format(DATE_FMT);
        }
    }

}

