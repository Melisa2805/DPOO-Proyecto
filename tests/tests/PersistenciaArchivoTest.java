package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import persistencia.PersistenciaArchivo;
import sistema.Plataforma;
import usuarios.Administrador;

public class PersistenciaArchivoTest {

    @Test
    void testGuardarYCargarPlataforma() throws Exception {
        Plataforma original = new Plataforma();
        Administrador admin = new Administrador("admin-" + System.nanoTime(), "pwd", "Admin Persistencia");
        assertTrue(original.registrarAdministrador(admin));

        // Directorio temporal
        Path tempDir = Files.createTempDirectory("plataforma-test-");
        String carpeta = tempDir.toFile().getAbsolutePath();

        // Guardar
        assertTrue(PersistenciaArchivo.guardar(original, carpeta),
                "La plataforma debe guardarse sin errores.");

        // Verificar que el archivo exista
        File archivo = new File(carpeta, "plataforma.dat");
        assertTrue(archivo.exists(), "El archivo de datos debe existir en disco.");

        // Cargar
        Plataforma cargada = PersistenciaArchivo.cargar(carpeta);
        assertNotNull(cargada, "La plataforma cargada no debe ser nula.");
        assertNotNull(cargada.getAdministrador(), "La plataforma cargada debe tener un administrador.");

        assertEquals(admin.getLogin(), cargada.getAdministrador().getLogin(),
                "El administrador cargado debe coincidir con el original.");
    }
}
