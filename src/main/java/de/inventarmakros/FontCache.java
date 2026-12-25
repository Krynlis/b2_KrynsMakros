package de.inventarmakros;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Local fonts never leave the device. Only Archivo Black has a fixed download URL. */
final class FontCache {
    static final String FILE="ArchivoBlack-Regular.ttf";
    static final String URL="https://fonts.gstatic.com/s/archivoblack/v23/HTxqL289NzCGg4MzN6KJ7eW6OYs.ttf";
    private static final String DIGEST="355b89d43e95edd50a58dad2029689c56027ef19cf9f2f03c9d3605e87ee182e";
    private static final int LENGTH=87996;
    private static CompletableFuture<byte[]> archivo;
    private static Path directory() {
        return FabricLoader.getInstance().getConfigDir().resolve("inventarmakros");
    }

    static synchronized CompletableFuture<byte[]> start() {
        if (archivo==null) {
            archivo=new CompletableFuture<>();
            Thread.ofVirtual().name("Inventarmakros-Schrift").start(() -> {
                try { archivo.complete(readOrFetch(directory())); }
                catch (Exception e) {
                    LoggerFactory.getLogger("Inventarmakros").warn("Archivo Black nicht verfügbar.",e);
                    archivo.complete(null);
                }
            });
        }
        return archivo;
    }

    static byte[] readOrFetch(Path dir) throws IOException {
        Path path=dir.resolve(FILE);
        if (Files.isRegularFile(path) && Files.size(path)==LENGTH) {
            byte[] data=Files.readAllBytes(path);
            if (valid(data)) return data;
        }
        if (Files.exists(dir.resolve("kein-font-download"))) return null;
        HttpsURLConnection http=(HttpsURLConnection)URI.create(URL).toURL().openConnection();
        http.setInstanceFollowRedirects(false);
        http.setConnectTimeout(2500);
        http.setReadTimeout(3000);
        byte[] data;
        try {
            if (http.getResponseCode()!=200) throw new IOException("Google Fonts HTTP "+http.getResponseCode());
            try (InputStream stream=http.getInputStream()) { data=stream.readNBytes(LENGTH+1); }
        } finally {
            http.disconnect();
        }
        if (!valid(data)) throw new IOException("Unerwartete Schriftdatei");
        Files.createDirectories(dir);
        Path tmp=Files.createTempFile(dir,"archivo-", ".tmp");
        try {
            Files.write(tmp,data);
            try { Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
        return data;
    }

    static boolean valid(byte[] data) {
        try {
            return data.length==LENGTH && DIGEST.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    static byte[] get(MacroFonts.Face face) throws Exception {
        if (face==MacroFonts.Face.ARCHIVO) return start().get(6,TimeUnit.SECONDS);
        boolean regular=face==MacroFonts.Face.REGULAR;
        String file=regular?"arial.ttf":"ariblk.ttf";
        String mac=regular?"Arial.ttf":"Arial Black.ttf";
        Path fonts=Path.of(System.getenv().getOrDefault("WINDIR","C:\\Windows"),"Fonts");
        Path[] places={fonts.resolve(file),directory().resolve(file),
            Path.of("/System/Library/Fonts/Supplemental",mac),Path.of("/Library/Fonts",mac),
            Path.of("/usr/share/fonts/truetype/msttcorefonts",mac.replace(' ','_')),
            Path.of("/usr/share/fonts/truetype/msttcorefonts",file)};
        for (Path path:places) if (Files.isRegularFile(path) && Files.size(path)<8_000_000) return Files.readAllBytes(path);
        return null;
    }
}
