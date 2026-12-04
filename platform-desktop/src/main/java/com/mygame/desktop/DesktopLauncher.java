package com.mygame.desktop;

import com.mygame.Main;
import com.mygame.GraphicsSettings;
import com.jme3.system.AppSettings;
import java.util.Locale;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

public final class DesktopLauncher {
    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String platform = os.contains(
                "mac") ? "macos"
                       : os.contains("win") ? "windows" : os.contains("linux") ? "linux" : "unsupported OS";
        if (!java.util.List.of("windows", "linux", "macos").contains(platform)) {
            throw new IllegalStateException("This project was not configured for " + platform);
        }
        Main game = new Main();
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Jaime's Canopy");
        try (InputStream icon = DesktopLauncher.class.getResourceAsStream("/icon.png")) {
            if (icon == null) throw new IllegalStateException("Desktop icon is missing");
            settings.setIcons(new Object[] { ImageIO.read(icon) });
        } catch (IOException error) {
            throw new IllegalStateException("Cannot load the desktop icon", error);
        }
        settings.setRenderer(AppSettings.LWJGL_OPENGL3);
        settings.setUseJoysticks(true);
        GraphicsSettings.load().applyDisplay(settings);
        game.setSettings(settings);
        game.setShowSettings(false);

        game.start();
    }
}
