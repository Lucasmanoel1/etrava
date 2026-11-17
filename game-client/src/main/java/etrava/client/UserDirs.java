package etrava.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Pastas do jogo no perfil do usuário: %APPDATA%\Etrava (D-012). Nunca a pasta de instalação. */
public final class UserDirs {
    private UserDirs() {}

    /**
     * Com a variável de ambiente {@code ETRAVA_USERDIR} (ou {@code -Detrava.userdir}), tudo vai para essa pasta:
     * é como os testes automáticos rodam sem tocar nos saves e nas opções de quem joga.
     */
    public static Path base() {
        String override = System.getProperty("etrava.userdir", System.getenv("ETRAVA_USERDIR"));
        if (override != null && !override.isBlank()) return Path.of(override);
        String appData = System.getenv("APPDATA");
        return appData != null && !appData.isBlank()
                ? Path.of(appData, "Etrava")
                : Path.of(System.getProperty("user.home"), ".etrava");
    }

    public static Path logs() { return ensure(base().resolve("logs")); }
    public static Path saves() { return ensure(base().resolve("saves")); }
    public static Path screenshots() { return ensure(base().resolve("screenshots")); }

    /**
     * Arquivos que o jogo refaz sozinho se faltarem (o atlas pronto, V8). {@code ETRAVA_CACHEDIR} ou
     * {@code -Detrava.cachedir} muda o lugar: as tarefas de teste apagam a pasta de usuário a cada rodada.
     */
    public static Path cache() {
        String override = System.getProperty("etrava.cachedir", System.getenv("ETRAVA_CACHEDIR"));
        return ensure(override != null && !override.isBlank() ? Path.of(override) : base().resolve("cache"));
    }

    private static Path ensure(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            // sem pasta de usuário o jogo ainda roda; só não grava ali
        }
        return dir;
    }
}
