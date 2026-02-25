package ru.otp.fileservice;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Вспомогательные методы для создания тестовых PDF.
 */
public final class TestPdfUtils {

    private TestPdfUtils() {
    }

    /**
     * Создаёт минимальный валидный PDF с указанным количеством страниц.
     */
    public static byte[] createPdfWithPages(int pageCount) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < pageCount; i++) {
                doc.addPage(new PDPage());
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);
            return baos.toByteArray();
        }
    }
}
