package com.exteragram.messenger.preferences

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.view.View
import android.widget.EditText
import android.widget.Toast
import com.exteragram.messenger.*
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.SharedConfig
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class LazergramExtraActivity : BasePreferencesActivity() {
    override fun onFragmentCreate(): Boolean {
        if (!com.exteragram.messenger.LazerGate.allow()) return false
        return super.onFragmentCreate()
    }


    override fun getTitle(): String = "LAZERGRAM Extra"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("Приватность и вид"))
        items.add(uCheck(1, "Защита экрана", lazerSecureScreen, "Запрет скриншотов, в недавних приложениях окно скрыто", searchable = false))
        items.add(uCheck(2, "Скрывать аватарки в чате", lazerHideAvatars, searchable = false))
        items.add(uButton(3, "Эффект фона чата", value = lazerEffectNames[lazerChatEffect.coerceIn(0, 3)], searchable = false))
        items.add(uCheck(4, "Компактные сообщения", SharedConfig.compactMode, "Штатный компактный режим, откройте чат заново", searchable = false))
        items.add(uButton(5, "Акцентный цвет LAZERGRAM", value = lazerAccentNames[lazerAccent.coerceIn(0, 4)], searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Музыка в профиле"))
        items.add(uCheck(10, "Музыка в профиле (локально)", lazerProfileMusicEnabled, searchable = false))
        items.add(uButton(11, "Трек", value = lazerProfileMusicName.ifEmpty { "выбрать" }, searchable = false))
        items.add(uButton(12, "Реакция аватарки", value = lazerMusicModes[lazerProfileMusicMode.coerceIn(0, 3)], searchable = false))
        items.add(uButton(13, "Чувствительность басов", value = "$lazerProfileMusicBassSens", searchable = false))
        items.add(uButton(14, "Чувствительность ритма", value = "$lazerProfileMusicRhythmSens", searchable = false))
        items.add(uButton(15, "Амплитуда пульсации", value = String.format(java.util.Locale.US, "%.2f", lazerProfileMusicScale / 100f), searchable = false))
        items.add(uCheck(16, "Свечение при басе", lazerProfileMusicGlow, searchable = false))
        items.add(uCheck(17, "Покачивание", lazerProfileMusicSway, searchable = false))
        items.add(uButton(18, "Цвет свечения", value = lazerMusicColorNames[lazerProfileMusicColor.coerceIn(0, 3)], searchable = false))
        items.add(UItem.asShadow("Видно только на этом устройстве. Серверный статус музыки не меняется."))

        items.add(UItem.asHeader("Подписчики и боты (визуально)"))
        items.add(uCheck(50, "Накрутка подписчиков", lazerFakeStatsEnabled, searchable = false))
        items.add(uButton(52, "Добавить подписчиков", value = "$lazerFakeSubs", searchable = false))
        items.add(uCheck(60, "Боты и звёзды за реакцию", lazerFakeBotsEnabled, searchable = false))
        items.add(uButton(61, "Сбросить визуальные звёзды", value = "$lazerFakeStars", searchable = false))
        items.add(UItem.asShadow("Видно только вам. Звёзды за реакцию списываются настоящие"))

        items.add(uButton(70, "Страница LAZERGRAM", searchable = false))
        items.add(uButton(71, "Ссылка на канал мода", value = lazerChannelLink.ifEmpty { "нет" }, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("PORTALMODS (локально)"))
        items.add(uCheck(80, "PORTALMODS (локально)", lazerPortalEnabled, searchable = false))
        if (lazerPortalEnabled) items.add(uButton(81, "Открыть PORTALMODS", searchable = false))
        items.add(uButton(82, "Добавить свой package", value = lazerPortalCustomPackages.ifEmpty { "нет" }, searchable = false))
        items.add(uButton(83, "Сбросить предупреждение", searchable = false))
        items.add(UItem.asShadow("Только переход между установленными приложениями. Ничего не скачивается"))

        items.add(UItem.asHeader("Настройки мода"))
        items.add(uButton(20, "Статус LAZERGRAM", searchable = false))
        items.add(uButton(21, "Экспорт настроек", subtext = "Копирует JSON в буфер обмена", searchable = false))
        items.add(uButton(22, "Импорт настроек", subtext = "Тумблеры реальных списаний не импортируются", searchable = false))
        items.add(uButton(23, "Сбросить все локальные визуалы", searchable = false))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (item.id) {
            1 -> toggleBooleanSettingAndRefresh(item) {
                lazerSecureScreen = it
                LazerSecure.apply(parentActivity?.window)
            }
            2 -> toggleBooleanSettingAndRefresh(item) { lazerHideAvatars = it }
            3 -> { lazerChatEffect = (lazerChatEffect + 1) % 4; refresh() }
            4 -> toggleBooleanSettingAndRefresh(item) { if (SharedConfig.compactMode != it) SharedConfig.compactMode = it }
            5 -> { lazerAccent = (lazerAccent + 1) % 5; refresh() }
            10 -> toggleBooleanSettingAndRefresh(item) { lazerProfileMusicEnabled = it }
            11 -> pickTrack()
            12 -> { lazerProfileMusicMode = (lazerProfileMusicMode + 1) % 4; refresh() }
            13 -> askNumber("Басы, 1–100", lazerProfileMusicBassSens, 1, 100) { lazerProfileMusicBassSens = it }
            14 -> askNumber("Ритм, 1–100", lazerProfileMusicRhythmSens, 1, 100) { lazerProfileMusicRhythmSens = it }
            15 -> askNumber("Амплитуда в %, 100–130", lazerProfileMusicScale, 100, 130) { lazerProfileMusicScale = it }
            16 -> toggleBooleanSettingAndRefresh(item) { lazerProfileMusicGlow = it }
            17 -> toggleBooleanSettingAndRefresh(item) { lazerProfileMusicSway = it }
            18 -> { lazerProfileMusicColor = (lazerProfileMusicColor + 1) % 4; refresh() }
            50 -> toggleBooleanSettingAndRefresh(item) { lazerFakeStatsEnabled = it }
            52 -> ask("Добавить подписчиков", lazerFakeSubs.toString()) {
                lazerFakeSubs = (it.trim().toIntOrNull() ?: 0).coerceIn(0, 100_000_000)
                refresh()
            }
            60 -> toggleBooleanSettingAndRefresh(item) { lazerFakeBotsEnabled = it }
            61 -> { lazerFakeStars = 0; refresh() }
            70 -> LazerPage.show(parentActivity)
            71 -> ask("Ссылка на канал мода", lazerChannelLink) {
                lazerChannelLink = it.trim()
                refresh()
            }
            80 -> toggleBooleanSettingAndRefresh(item) { lazerPortalEnabled = it }
            81 -> parentActivity?.let { it.startActivity(android.content.Intent(it, com.exteragram.messenger.LazergramPortalActivity::class.java)) }
            82 -> ask("Свои package (через ;)", lazerPortalCustomPackages) {
                lazerPortalCustomPackages = it.trim()
                refresh()
            }
            83 -> { lazerPortalWarned = false; toast("Предупреждение будет показано снова") }
            20 -> showStatus()
            21 -> {
                AndroidUtilities.addToClipboard(exportLazerSettings())
                toast("Настройки скопированы")
            }
            22 -> ask("Вставьте JSON настроек", "") {
                val count = importLazerSettings(it)
                toast(if (count < 0) "Это не JSON настроек" else "Применено: $count. Перезапустите приложение")
                refresh()
            }
            23 -> {
                resetLazerExtra()
                LazerSecure.apply(parentActivity?.window)
                refresh()
                toast("Визуалы сброшены")
            }
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != PICK_TRACK || resultCode != Activity.RESULT_OK) return
        val uri: Uri = data?.data ?: return
        val ctx = parentActivity ?: return
        try {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            var name = "трек"
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) name = it.getString(0) ?: name
            }
            lazerProfileMusicUri = uri.toString()
            lazerProfileMusicName = name
            refresh()
        } catch (e: Exception) {
            FileLog.e(e)
            toast("Не удалось открыть файл")
        }
    }

    private fun pickTrack() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
        }
        try {
            startActivityForResult(intent, PICK_TRACK)
        } catch (e: Exception) {
            FileLog.e(e)
        }
    }

    private fun showStatus() {
        val ctx = parentActivity ?: return
        fun on(v: Boolean) = if (v) "вкл" else "выкл"
        val text = "Призрак, не читать: ${on(lazerGhostRead)}\n" +
            "Призрак, не печатает: ${on(lazerGhostTyping)}\n" +
            "Призрак, не в сети: ${on(lazerGhostOnline)}\n" +
            "Удалённые сообщения остаются: ${on(lazerGhostKeepDeleted)}\n" +
            "Локальные покупки: ${on(lazerBuyEnabled)}\n" +
            "Запрет реальных списаний: ${on(LazerPurchaseRouter.blocksReal())}\n" +
            "Режим iPhone: ${on(lazerIosMode)}\n" +
            "Баланс: ★ $lazerLocalStars · GRAM ${LazerPurchaseRouter.gram(lazerLocalTonNano)}"
        AlertDialog.Builder(ctx).setTitle("Статус LAZERGRAM").setMessage(text).setPositiveButton("OK", null).show()
    }

    private fun refresh() {
        listView.adapter?.update(true)
    }

    private fun toast(text: String) {
        parentActivity?.let { Toast.makeText(it, text, Toast.LENGTH_SHORT).show() }
    }

    private fun askNumber(title: String, current: Int, min: Int, max: Int, onSave: (Int) -> Unit) {
        ask(title, current.toString()) { v ->
            v.toIntOrNull()?.let { onSave(it.coerceIn(min, max)) }
            refresh()
        }
    }

    private fun ask(title: String, current: String, onSave: (String) -> Unit) {
        val ctx = parentActivity ?: return
        val input = EditText(ctx).apply { setText(current) }
        AlertDialog.Builder(ctx).setTitle(title).setView(input)
            .setPositiveButton("OK") { _, _ -> onSave(input.text.toString().trim()) }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private companion object {
        const val PICK_TRACK = 7421
    }
}
