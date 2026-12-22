package com.tastetrack.web;

import com.tastetrack.service.ServiceRegistry;
import com.tastetrack.util.SingleInstanceLock;

import java.awt.Desktop;
import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Entry point for running TasteTrack's responsive Web UI backed by the local Java server and storage.
 */
public final class TasteTrackWebApp {
    private TasteTrackWebApp() {
    }

    public static void main(String[] args) throws Exception {
        String envData = System.getenv("TASTETRACK_DATA_DIR");
        Path dataDir = (envData != null && !envData.isBlank()) ? Paths.get(envData) : Paths.get("tastetrack-data");

        String envPort = System.getenv("PORT");
        int port = (envPort != null && !envPort.isBlank()) ? Integer.parseInt(envPort.trim()) : 8080;

        String envHost = System.getenv("HOST");
        String host = (envHost != null && !envHost.isBlank())
                ? envHost.trim()
                : ((envPort != null && !envPort.isBlank()) ? "0.0.0.0" : "127.0.0.1");

        boolean openBrowser = (envPort == null || envPort.isBlank());

        if (args != null) {
            for (String arg : args) {
                if (arg.startsWith("--data-dir=")) {
                    dataDir = Paths.get(arg.substring("--data-dir=".length()));
                } else if (arg.startsWith("--port=")) {
                    port = Integer.parseInt(arg.substring("--port=".length()));
                } else if (arg.startsWith("--host=")) {
                    host = arg.substring("--host=".length());
                } else if (arg.equals("--no-browser")) {
                    openBrowser = false;
                }
            }
        }

        SingleInstanceLock lock = new SingleInstanceLock(dataDir);
        if (!lock.tryAcquire()) {
            System.err.println("Another TasteTrack instance is already running for " + dataDir.toAbsolutePath());
            System.exit(1);
        }

        ServiceRegistry registry = new ServiceRegistry(dataDir);
        TasteTrackWebServer server = new TasteTrackWebServer(registry, host, port);
        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop();
            lock.close();
        }));

        String url = "http://" + ("0.0.0.0".equals(host) ? "localhost" : host) + ":" + server.getPort() + "/";
        System.out.println("TasteTrack Web UI running at http://" + host + ":" + server.getPort() + "/");
        System.out.println("Local data directory: " + dataDir.toAbsolutePath());

        if (openBrowser && Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().browse(URI.create(url));
            } catch (Exception ignored) {
            }
        }
    }
}
