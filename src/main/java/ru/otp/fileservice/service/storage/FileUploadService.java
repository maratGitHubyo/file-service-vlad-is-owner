package ru.otp.fileservice.service.storage;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.otp.fileservice.dto.UploadResponse;
import ru.otp.fileservice.exception.UploadFailedException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Сервис загрузки файлов в MinIO бакет.
 * <p>
 * Формат ключа: {@code subfolder/yyyy-MM-dd/id}
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadService {

    /**
     * Клиент MinIO, используемый для операций записи объектов.
     */
    private final MinioClient minioClient;

    /**
     * Имя бакета, в который сохраняются файлы.
     */
    private final String bucket;

    /**
     * Сохраняет файл и возвращает данные о загрузке.
     */
    @NonNull
    public UploadResponse storeFile(@NonNull MultipartFile file,
                                    @NonNull String subfolder) {
        if (file.isEmpty()) {
            throw new IllegalStateException("File is empty");
        }

        String originalFilename = file.getOriginalFilename();
        String safeId = StoragePaths.generateId();
        String objectName = StoragePaths.objectName(subfolder, safeId, LocalDate.now());

        log.info("Saving file: safeId={} -> objectName={}", safeId, objectName);

        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .stream(is, file.getSize(), -1)
                            .contentType(file.getContentType() != null
                                    ? file.getContentType()
                                    : "application/octet-stream")
                            .build()
            );

            log.debug("File saved successfully to {}", objectName);
            String uploadDate = LocalDate.now().format(DateTimeFormatter.ISO_DATE);

            return new UploadResponse(
                    safeId,
                    originalFilename,
                    file.getSize(),
                    uploadDate
            );
        } catch (Exception e) {
            log.error("MinIO save failed for object={}", objectName, e);
            throw new UploadFailedException(safeId, e);
        }
    }

    /**
     * Сохраняет исходный файл в хранилище с датным префиксом и заданным {@code safeId}.
     *
     * <p>Метод используется для сценариев, где безопасный идентификатор заранее известен
     * (например, сформирован на более высоком уровне) и должен быть напрямую использован в ключе.</p>
     *
     * <p><b>Особенности:</b></p>
     * <ul>
     *   <li>Тип содержимого задаётся жёстко как {@code application/pdf}, метод ориентирован на PDF‑файлы.</li>
     *   <li>Ключ формируется по схеме {@code subfolder/yyyy-MM-dd/safeId} с использованием текущей даты.</li>
     *   <li>При ошибке записи в MinIO выбрасывается {@link UploadFailedException} с указанным {@code safeId}.</li>
     * </ul>
     *
     * @param file      файл из HTTP‑запроса (ожидается PDF)
     * @param subfolder логическая подпапка бакета
     * @param safeId    безопасный идентификатор файла
     * @return тот же {@code safeId}, который был передан на вход
     * @throws UploadFailedException при ошибках записи в MinIO
     */
    @NonNull
    public String saveOriginalFile(@NonNull MultipartFile file,
                                   @NonNull String subfolder,
                                   @NonNull String safeId) {
        String objectName = StoragePaths.objectName(subfolder, safeId, LocalDate.now());
        log.info("Saving file: id={} -> objectName={}", safeId, objectName);

        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .stream(is, file.getSize(), -1)
                            .contentType("application/pdf")
                            .build()
            );
            log.debug("File saved successfully to {}", objectName);
            return safeId;
        } catch (Exception e) {
            log.error("MinIO save failed for id={}, object={}", safeId, objectName, e);
            throw new UploadFailedException(safeId, e);
        }
    }

    /**
     * Сохраняет файл по байтовому массиву с датным префиксом и заданным {@code safeId}.
     *
     * <p>Метод предназначен для внутренних сценариев, когда содержимое файла уже получено
     * в виде массива байт (например, результат обработки PDF) и не завязано на {@link MultipartFile}.</p>
     *
     * <p><b>Особенности:</b></p>
     * <ul>
     *   <li>Тип содержимого всегда {@code application/pdf}, метод сфокусирован на PDF‑файлах.</li>
     *   <li>Ключ формируется по схеме {@code subfolder/yyyy-MM-dd/safeId} с использованием текущей даты.</li>
     *   <li>При ошибке записи выбрасывается {@link UploadFailedException} с указанным {@code safeId}.</li>
     * </ul>
     *
     * @param fileBytes байты файла (ожидается PDF-содержимое)
     * @param subfolder логическая подпапка бакета
     * @param safeId    безопасный идентификатор файла
     * @throws UploadFailedException при ошибках записи в MinIO
     */
    public void saveFileFromBytes(@NonNull byte[] fileBytes,
                                  @NonNull String subfolder,
                                  @NonNull String safeId) {
        String objectName = StoragePaths.objectName(subfolder, safeId, LocalDate.now());
        log.debug("Saving bytes to: {}", objectName);

        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .stream(new ByteArrayInputStream(fileBytes), fileBytes.length, -1)
                            .contentType("application/pdf")
                            .build()
            );
            log.debug("Bytes saved successfully: {}", objectName);
        } catch (Exception e) {
            log.error("MinIO bytes save failed for id={}", safeId, e);
            throw new UploadFailedException(safeId, e);
        }
    }
}
