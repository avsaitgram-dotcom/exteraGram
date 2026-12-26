/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** Поиск по списку известных модов и проверка APK. Только официальные источники. */
final class LazerStore {

    private static final int PICK = 7301;

    /** название, package, официальная страница, репозиторий GitHub с релизами (или пусто) */
    private static final String[][] CATALOG = {
            {"exteraGram", "com.exteragram.messenger", "https://t.me/exteraReleases", ""},
            {"Nekogram", "tw.nekomimi.nekogram", "https://t.me/nekoupdates", ""},
            {"AyuGram", "com.radolyn.ayugram", "https://github.com/AyuGram/AyuGram4A", "AyuGram/AyuGram4A"},
    };

    private final Activity activity;
    private final LinearLayout result;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean destroyed;

    LazerStore(Activity activity, LinearLayout page) {
        this.activity = activity;
        final EditText field = new EditText(activity);
        field.setHint("Название мода");
        field.setSingleLine();
        field.setTextColor(Color.WHITE);
        field.setHintTextColor(Color.GRAY);
        page.addView(field);
        page.addView(button("Найти мод", () -> search(field.getText().toString())));
        page.addView(button("Проверить скачанный APK", () -> {
            final Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            activity.startActivityForResult(intent, PICK);
        }));
        result = new LinearLayout(activity);
        result.setOrientation(LinearLayout.VERTICAL);
        page.addView(result);
    }

    void destroy() {
        destroyed = true;
        handler.removeCallbacksAndMessages(null);
    }

    private void search(String query) {
        final String q = query.trim().toLowerCase();
        result.removeAllViews();
        if (q.isEmpty()) return;
        result.addView(new ProgressBar(activity));
        text("Минуту, ищу приложение…");
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(() -> {
            result.removeAllViews();
            for (String[] mod : CATALOG) {
                if (mod[0].toLowerCase().contains(q)) {
                    show(mod);
                    return;
                }
            }
            text("Такого мода нет в проверенном списке.");
        }, 1500);
    }

    private void show(String[] mod) {
        text(mod[0] + "\nPackage: " + mod[1] + "\nОфициальный источник: " + mod[2]);
        result.addView(button("Открыть официальную страницу", () -> open(Uri.parse(mod[2]))));
        if (mod[3].isEmpty()) {
            text("Скачайте APK там, затем нажмите «Проверить скачанный APK».");
            return;
        }
        final TextView status = text("Смотрю релизы на GitHub…");
        new Thread(() -> {
            try {
                final JSONObject release = new JSONObject(read("https://api.github.com/repos/" + mod[3] + "/releases/latest"));
                final JSONArray assets = release.getJSONArray("assets");
                JSONObject apk = null;
                for (int i = 0; i < assets.length(); i++) {
                    final JSONObject asset = assets.getJSONObject(i);
                    final String name = asset.getString("name");
                    if (name.endsWith(".apk") && (apk == null || name.contains("arm64"))) apk = asset;
                }
                if (apk == null) throw new IllegalStateException("no apk");
                final JSONObject found = apk;
                final String info = "Версия: " + release.getString("tag_name")
                        + "\nДата: " + release.getString("published_at").substring(0, 10)
                        + "\nРазмер: " + found.getLong("size") / 1048576 + " МБ\nФайл: " + found.getString("name");
                final String url = found.getString("browser_download_url");
                final String name = found.getString("name");
                post(() -> {
                    status.setText(info);
                    result.addView(button("Скачать в фоне", () -> download(url, name, mod[1])));
                });
            } catch (Exception e) {
                post(() -> status.setText("На GitHub готового APK не нашлось. Откройте официальную страницу."));
            }
        }).start();
    }

    private static String read(String address) throws Exception {
        final HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        try (InputStream in = connection.getInputStream()) {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            final byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return out.toString("UTF-8");
        } finally {
            connection.disconnect();
        }
    }

    private void download(String url, String name, String expected) {
        final DownloadManager manager = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
        final DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setAllowedOverMetered(false)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
        try {
            final long id = manager.enqueue(request);
            final TextView status = text("Загрузка идёт (только по Wi-Fi)…");
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    int state = DownloadManager.STATUS_FAILED;
                    try (Cursor c = manager.query(new DownloadManager.Query().setFilterById(id))) {
                        if (c != null && c.moveToFirst()) state = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    }
                    if (state == DownloadManager.STATUS_SUCCESSFUL) {
                        status.setText("Скачано");
                        inspect(manager.getUriForDownloadedFile(id), expected);
                    } else if (state == DownloadManager.STATUS_FAILED) {
                        status.setText("Загрузка не удалась");
                    } else {
                        handler.postDelayed(this, 1000);
                    }
                }
            }, 1000);
        } catch (Exception e) {
            text("Не удалось начать загрузку. Откройте официальную страницу.");
        }
    }

    void onResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == PICK && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            result.removeAllViews();
            inspect(data.getData(), null);
        }
    }

    private void inspect(Uri uri, String expected) {
        final TextView status = text("Читаю APK…");
        new Thread(() -> {
            final File copy = new File(activity.getCacheDir(), "lazer_check.apk");
            try {
                final MessageDigest digest = MessageDigest.getInstance("SHA-256");
                try (InputStream in = activity.getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(copy)) {
                    final byte[] buffer = new byte[65536];
                    for (int n; (n = in.read(buffer)) > 0; ) {
                        digest.update(buffer, 0, n);
                        out.write(buffer, 0, n);
                    }
                }
                final String sha = hex(digest.digest());
                final PackageInfo info = activity.getPackageManager()
                        .getPackageArchiveInfo(copy.getAbsolutePath(), PackageManager.GET_SIGNATURES);
                if (info == null) throw new IllegalStateException("not apk");
                String signer = "не прочитана";
                if (info.signatures != null && info.signatures.length > 0) {
                    final Signature signature = info.signatures[0];
                    signer = hex(MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()));
                }
                String report = "Package: " + info.packageName + "\nВерсия: " + info.versionName
                        + "\nПодпись: " + signer + "\nSHA-256: " + sha;
                if (expected != null && !expected.equals(info.packageName)) {
                    report += "\n\n⚠️ Package не совпадает с ожидаемым. Не устанавливайте.";
                }
                report += "\n\nЭто сведения о файле, а не проверка на вирусы.";
                final String text = report;
                final boolean safeToOffer = expected == null || expected.equals(info.packageName);
                post(() -> {
                    status.setText(text);
                    result.addView(button("Проверить на VirusTotal",
                            () -> open(Uri.parse("https://www.virustotal.com/gui/file/" + sha))));
                    if (safeToOffer) {
                        result.addView(button("Установить", () -> {
                            final Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(uri, "application/vnd.android.package-archive");
                            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            try {
                                activity.startActivity(intent);
                            } catch (Exception e) {
                                text("Откройте файл через «Загрузки».");
                            }
                        }));
                    }
                });
            } catch (Exception e) {
                post(() -> status.setText("Не удалось прочитать файл как APK."));
            } finally {
                copy.delete();
            }
        }).start();
    }

    private static String hex(byte[] bytes) {
        final StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format("%02x", b & 0xff));
        return out.toString();
    }

    private void post(Runnable action) {
        handler.post(() -> {
            if (!destroyed) action.run();
        });
    }

    private void open(Uri uri) {
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            text("Не удалось открыть ссылку.");
        }
    }

    private TextView text(String value) {
        final TextView view = new TextView(activity);
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setTextSize(14);
        view.setTextIsSelectable(true);
        view.setPadding(0, dp(8), 0, dp(8));
        result.addView(view);
        return view;
    }

    private Button button(String title, Runnable action) {
        final Button button = new Button(activity);
        button.setText(title);
        button.setAllCaps(false);
        button.setOnClickListener(v -> action.run());
        return button;
    }
}
