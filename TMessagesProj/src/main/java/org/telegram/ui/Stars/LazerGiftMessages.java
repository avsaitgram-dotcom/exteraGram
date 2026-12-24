package org.telegram.ui.Stars;

import com.exteragram.messenger.LazerConfig;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LAZERGRAM: подарок NFT уходит в чат обычным сообщением со ссылкой t.me/nft/..., его видят оба.
 * Если у получателя установлен мод, он находит такое сообщение и добавляет NFT себе в профиль (визуально).
 */
public class LazerGiftMessages implements NotificationCenter.NotificationCenterDelegate {

    private static final String PREFIX = "🎁 LAZERGRAM";
    private static final Pattern LINK = Pattern.compile("https://t\\.me/nft/([A-Za-z0-9_]+-\\d+)");
    private static final int MAX_OWNED = 50;

    private final int account;

    public LazerGiftMessages(int account) {
        this.account = account;
    }

    /** Отправляет в чат сообщение о подарке NFT. */
    public static void sendNft(int account, long dialogId, TL_stars.TL_starGiftUnique gift) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        final String title = gift.title == null || gift.title.isEmpty() ? "NFT" : gift.title;
        final String text = PREFIX + ": дарю NFT " + title + " #" + gift.num + "\nhttps://t.me/nft/" + gift.slug;
        SendMessagesHelper.getInstance(account).sendMessage(
                SendMessagesHelper.SendMessageParams.of(text, dialogId, null, null, null, true, null, null, null, true, 0, 0, null, false));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void didReceivedNotification(int id, int acc, Object... args) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        if (id != NotificationCenter.didReceiveNewMessages || args == null || args.length < 2) return;
        if (!(args[0] instanceof Long) || !(args[1] instanceof ArrayList)) return;
        final long dialogId = (Long) args[0];
        if (dialogId <= 0) return; // только личные чаты
        for (Object o : (ArrayList<Object>) args[1]) {
            if (!(o instanceof MessageObject)) continue;
            final MessageObject m = (MessageObject) o;
            if (m.isOutOwner() || m.messageOwner == null || m.messageOwner.message == null) continue;
            final String text = m.messageOwner.message;
            if (!text.startsWith(PREFIX)) continue;
            final Matcher matcher = LINK.matcher(text);
            if (!matcher.find()) continue;
            final String slug = matcher.group(1);
            if (LazerConfig.lazerNftSlugs().size() >= MAX_OWNED) return;
            final int before = LazerConfig.lazerNftSlugs().size();
            LazerConfig.lazerAddNftSlug(slug);
            if (LazerConfig.lazerNftSlugs().size() > before) {
                BulletinFactory.global().createSimpleBulletin(R.raw.contact_check, "Тебе подарили NFT: " + slug + " (LAZERGRAM)").show();
            }
        }
    }
}
