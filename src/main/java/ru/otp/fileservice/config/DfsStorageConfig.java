package ru.otp.fileservice.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.otp.fileservice.exception.FileStorageException;
import ru.otp.fileservice.service.storage.DfsFileStorageService;
import ru.otp.fileservice.service.storage.FileStorageService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Конфигурация интеграции с DFS (распределённой файловой системой).
 *
 * <p>Ожидается, что DFS уже смонтирована в файловую систему хоста и доступна
 * по пути {@code dfs.root-path}. Это может быть NFS, CephFS, HDFS‑mount и т.п.</p>
 *
 * <p>При {@code storage.type=dfs} регистрируется бин {@link FileStorageService},
 * совместимый с существующим {@code FileStorageFacade} и контроллерами.</p>
 */
@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "storage", name = "type", havingValue = "dfs")
public class DfsStorageConfig {

    /**
     * Корневая директория DFS.
     *
     * @param rootPath строковый путь до смонтированного каталога DFS
     * @return {@link Path} корневой директории
     *
     * @throws FileStorageException если директория не существует и не может быть создана
     */
    @Bean
    public Path dfsRootPath(@Value("${dfs.root-path:/var/lib/app-dfs}") String rootPath) {
        Path path = Paths.get(rootPath).toAbsolutePath().normalize();
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path);
                log.info("DFS root directory created: {}", path);
            } else {
                log.info("DFS root directory exists: {}", path);
            }
        } catch (Exception e) {
            throw new FileStorageException("Failed to initialize DFS root directory: " + path, e);
        }
        return path;
    }

    /**
     * Основной бин {@link FileStorageService}, использующий DFS как бэкенд.
     *
     * <p>Помечен как {@link Primary}, чтобы переопределить MinIO‑реализацию
     * при активном профиле {@code storage.type=dfs}.</p>
     */
    @Bean
    @Primary
    public FileStorageService dfsFileStorageService(Path dfsRootPath) {
        return new DfsFileStorageService(dfsRootPath);
    }
}

