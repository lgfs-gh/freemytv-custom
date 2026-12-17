package io.freemytv;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.view.InputDevice;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class RetroGames {
    static final String PACKAGE = "com.retroarch.ra32";
    private static final String MAIN = "com.retroarch.browser.mainmenu.MainMenuActivity";
    private static final String PLAYER = "com.retroarch.browser.retroactivity.RetroActivityFuture";
    private static final String LIBRARY = "retro-library";
    static final String CONTROLLERS = "retro-controls";
    private static final String GAME_PREFIX = "retro-local/";

    private RetroGames() {}

    static boolean isGame(HomeApps.Item item) {
        return item.kind == HomeApps.RETRO && item.key.startsWith(GAME_PREFIX);
    }

    static void addShortcuts(Context context, List<HomeApps.Item> items) {
        for (Map.Entry<String, Game> entry : library(context).entrySet()) {
            Game game = entry.getValue();
            HomeApps.Item item = HomeApps.action(HomeApps.RETRO, entry.getKey(), game.label, "gamepad");
            if (game.cover.isFile()) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(game.cover.getPath(), options);
                options.inJustDecodeBounds = false;
                options.inSampleSize = 1;
                while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 512) {
                    options.inSampleSize *= 2;
                }
                item.setTile(BitmapFactory.decodeFile(game.cover.getPath(), options));
            }
            items.add(item);
        }
        items.add(HomeApps.action(HomeApps.RETRO, LIBRARY, Ui.tr("Game library"), "apps"));
        items.add(HomeApps.action(HomeApps.RETRO, CONTROLLERS, Ui.tr("Bluetooth controllers"), "bluetooth"));
    }

    private static Map<String, Game> library(Context context) {
        Map<String, Game> games = new LinkedHashMap<>();
        File storage = Environment.getExternalStorageDirectory();
        String appMedia = "Android/media/" + context.getPackageName();
        File internal = new File(storage, appMedia);
        File local = new File(internal, "RetroGames");
        readCatalog(games, local, local, true);
        if (Build.VERSION.SDK_INT >= 30) {
            StorageManager manager = context.getSystemService(StorageManager.class);
            if (manager != null) {
                for (StorageVolume volume : manager.getStorageVolumes()) {
                    String id = volume.getUuid();
                    File mount = volume.getDirectory();
                    if (!volume.isRemovable() || id == null || !id.matches("[A-Za-z0-9-]{1,64}") || mount == null) continue;
                    File catalog = new File(internal, "UsbCatalog/" + id);
                    File content = new File(mount, appMedia + "/RetroGames");
                    readCatalog(games, catalog, content, false);
                }
            }
        }
        return games;
    }

    private static void readCatalog(Map<String, Game> games, File catalog, File content, boolean requireLocalFile) {
        File index = new File(catalog, "catalog.json");
        if (!index.isFile() || index.length() > 256 * 1024) return;
        try {
            JSONArray entries = new JSONArray(new String(Files.readAllBytes(index.toPath()), StandardCharsets.UTF_8));
            for (int i = 0; i < entries.length(); i++) {
                JSONObject item = entries.optJSONObject(i);
                if (item == null) continue;
                String system = item.optString("system");
                String name = item.optString("file");
                String label = item.optString("title").trim();
                String core = coreFor(system, name);
                if (label.isEmpty() || label.length() > 100 || !name.matches("[^/\\\\\\p{Cntrl}]{1,240}") || core == null) continue;
                File rom = new File(content, system + "/" + name);
                if (requireLocalFile && !rom.isFile()) continue;
                File art = new File(catalog, system + "/" + name.substring(0, name.lastIndexOf('.')) + ".png");
                String key = GAME_PREFIX + system + "/" + label.toLowerCase(Locale.ROOT);
                games.putIfAbsent(key, new Game(label, rom, art, core));
            }
        } catch (IOException | JSONException ignored) {
            // A catalog is optional and may be replaced while the launcher is running.
        }
    }

    private static String coreFor(String system, String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        switch (system) {
            case "SNES": return lower.matches(".+\\.(sfc|smc)") ? "snes9x2005" : null;
            case "GBA": return lower.matches(".+\\.(gba|gbc|gb)") ? "mgba" : null;
            case "PSX": return lower.matches(".+\\.(chd|cue|pbp|m3u)") ? "pcsx_rearmed" : null;
            case "PS2": return lower.matches(".+\\.(iso|cso)") ? "play" : null;
            default: return null;
        }
    }

    private static final class Game {
        final String label, core;
        final File rom, cover;

        Game(String label, File rom, File cover, String core) {
            this.label = label;
            this.rom = rom;
            this.cover = cover;
            this.core = core;
        }
    }

    static String connectedControllers() {
        StringBuilder names = new StringBuilder();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device == null || device.isVirtual() || !device.isExternal()
                    || (device.getSources() & InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD) continue;
            if (names.length() > 0) names.append(" · ");
            names.append(device.getName());
        }
        return names.toString();
    }

    static String open(Activity activity, String key) {
        if (CONTROLLERS.equals(key)) {
            Intent pairing = new Intent("com.google.android.intent.action.CONNECT_INPUT")
                    .setPackage("com.android.tv.settings");
            if (start(activity, pairing)) return null;
            Intent settings = HomeApps.bluetoothScreen(activity);
            return settings != null && start(activity, settings) ? null : Ui.tr("Bluetooth settings unavailable.");
        }
        Intent menu = new Intent().setClassName(PACKAGE, MAIN);
        if (menu.resolveActivity(activity.getPackageManager()) == null) return Ui.tr("Install RetroArch (32-bit) first.");
        if (LIBRARY.equals(key)) return start(activity, menu) ? null : Ui.tr("Could not open RetroArch.");

        Game game = library(activity).get(key);
        if (game == null) return Ui.tr("Add your game file to the Free My TV library.");
        android.content.pm.ApplicationInfo emulator;
        try {
            emulator = activity.getPackageManager().getApplicationInfo(PACKAGE, 0);
        } catch (PackageManager.NameNotFoundException ignored) {
            return Ui.tr("Install RetroArch (32-bit) first.");
        }
        File storage = Environment.getExternalStorageDirectory();
        File external = new File(storage, "Android/data/" + PACKAGE + "/files");
        Intent intent = new Intent().setClassName(PACKAGE, PLAYER)
                .putExtra("ROM", game.rom.getAbsolutePath())
                .putExtra("LIBRETRO", emulator.dataDir + "/cores/" + game.core + "_libretro_android.so")
                .putExtra("CONFIGFILE", new File(external, "retroarch.cfg").getPath())
                .putExtra("DATADIR", emulator.dataDir)
                .putExtra("EXTERNAL", external.getPath())
                .putExtra("SDCARD", storage.getPath())
                .putExtra("APK", emulator.sourceDir);
        return start(activity, intent) ? null : Ui.tr("Could not open RetroArch.");
    }

    private static boolean start(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException ignored) {
            return false;
        }
    }
}
