package org.telegram.ui.Stars;

import android.os.SystemClock;

import com.exteragram.messenger.LazerConfig;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** LAZERGRAM: синхронизация визуальных NFT между пользователями мода через сервер lazergram_sync.py. */
public class LazerSync {

    private static final long TTL_MS = 60_000;
    private static final HashMap<Long, ArrayList<String>> remote = new HashMap<>();
    private static final HashMap<Long, Long> fetchedAt = new HashMap<>();

    public static boolean enabled() {
        return !LazerConfig.getLazerSyncUrl().trim().isEmpty();
    }

    public static List<String> getRemote(long userId) {
        final ArrayList<String> list = remote.get(userId);
        return list == null ? new ArrayList<String>() : list;
    }

    private static String base() {
        String url = LazerConfig.getLazerSyncUrl().trim();
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        return url;
    }

    private static String request(String method, String url, String body) throws Exception {
        final HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestMethod(method);
            c.setRequestProperty("X-Lazer-Key", LazerConfig.getLazerSyncKey());
            if (body != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                final OutputStream os = c.getOutputStream();
                os.write(body.getBytes(StandardCharsets.UTF_8));
                os.close();
            }
            if (c.getResponseCode() != 200) {
                throw new Exception("HTTP " + c.getResponseCode());
            }
            final BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
            final StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    /** Отправляет на сервер список моих NFT. Тихо ничего не делает, если сервер не задан или недоступен. */
    public static void publish(long userId, List<String> slugs) {
        if (!enabled() || userId == 0) return;
        final String url = base() + "/nft/" + userId;
        final String body;
        try {
            final JSONArray arr = new JSONArray();
            for (String s : slugs) arr.put(s);
            body = new JSONObject().put("slugs", arr).toString();
        } catch (Exception e) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                request("POST", url, body);
            } catch (Exception ignore) {
            }
        });
    }

    /** Загружает NFT другого пользователя мода (не чаще раза в минуту). Если список изменился, вызывает changed на UI-потоке. */
    public static void fetch(long userId, Runnable changed) {
        if (!enabled() || userId <= 0) return;
        final long now = SystemClock.elapsedRealtime();
        final Long last = fetchedAt.get(userId);
        if (last != null && now - last < TTL_MS) return;
        fetchedAt.put(userId, now);
        final String url = base() + "/nft/" + userId;
        Utilities.globalQueue.postRunnable(() -> {
            ArrayList<String> slugs = null;
            try {
                final JSONArray arr = new JSONObject(request("GET", url, null)).getJSONArray("slugs");
                slugs = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) slugs.add(arr.getString(i));
            } catch (Exception ignore) {
            }
            final ArrayList<String> result = slugs;
            AndroidUtilities.runOnUIThread(() -> {
                if (result != null && !result.equals(remote.get(userId))) {
                    remote.put(userId, result);
                    if (changed != null) changed.run();
                }
            });
        });
    }
}
