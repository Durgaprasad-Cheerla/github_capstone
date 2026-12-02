package org.example.reading.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.AccessDeniedException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReadingShelfIoTest {
    @Test
    @DisplayName("NFR-02: access-denied directory sync reports unsupported with its cause")
    void accessDeniedDirectorySyncIsReportedAsUnsupported(@TempDir Path temporaryDirectory) {
        AccessDeniedException accessDenied =
                new AccessDeniedException(temporaryDirectory.toString());
        ReadingShelfIo.NioReadingShelfIo io =
                new ReadingShelfIo.NioReadingShelfIo(directory -> {
                    throw accessDenied;
                });

        UnsupportedOperationException failure = assertThrows(
                UnsupportedOperationException.class,
                () -> io.syncDirectory(temporaryDirectory));

        assertSame(accessDenied, failure.getCause());
    }
}
