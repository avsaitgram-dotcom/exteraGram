package org.telegram.ui.Stars;

import com.exteragram.messenger.LazerConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.tl.TL_stars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** LAZERGRAM: настоящие NFT по слагу (t.me/nft/Slug-123), загружаются с сервера Telegram и кешируются. */
public class LazerNftCache {

    public interface Callback {
        void done(TL_stars.TL_starGiftUnique gift);
    }

    private static final HashMap<String, TL_stars.TL_starGiftUnique> cache = new HashMap<>();
    private static final HashMap<String, ArrayList<Callback>> pending = new HashMap<>();

    public static TL_stars.TL_starGiftUnique getCached(String slug) {
        return cache.get(slug.toLowerCase());
    }

    /** Вызывает callback на UI-потоке: с NFT или с null, если такого NFT нет. */
    public static void load(int account, String slug, Callback callback) {
        final String key = slug.toLowerCase();
        final TL_stars.TL_starGiftUnique cached = cache.get(key);
        if (cached != null) {
            callback.done(cached);
            return;
        }
        ArrayList<Callback> waiting = pending.get(key);
        if (waiting != null) {
            waiting.add(callback);
            return;
        }
        waiting = new ArrayList<>();
        waiting.add(callback);
        pending.put(key, waiting);
        final TL_stars.getUniqueStarGift req = new TL_stars.getUniqueStarGift();
        req.slug = slug;
        ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> AndroidUtilities.runOnUIThread(() -> {
            final ArrayList<Callback> done = pending.remove(key);
            TL_stars.TL_starGiftUnique gift = null;
            if (res instanceof TL_stars.TL_payments_uniqueStarGift && ((TL_stars.TL_payments_uniqueStarGift) res).gift instanceof TL_stars.TL_starGiftUnique) {
                gift = (TL_stars.TL_starGiftUnique) ((TL_stars.TL_payments_uniqueStarGift) res).gift;
                cache.put(key, gift);
            }
            if (done != null) {
                for (Callback c : done) c.done(gift);
            }
        }));
    }

    /**
     * Слаги NFT, которые нужно показать в профиле dialogId: свои (если это я), либо подаренные мной
     * и полученные с сервера синхронизации от другого пользователя мода.
     * onRemoteChanged вызывается, когда с сервера пришёл новый список.
     */
    public static List<String> slugsFor(int account, long dialogId, Runnable onRemoteChanged) {
        final long self = UserConfig.getInstance(account).getClientUserId();
        if (dialogId == 0 || dialogId == self) {
            return LazerConfig.lazerNftSlugs();
        }
        final ArrayList<String> out = new ArrayList<>(LazerConfig.lazerGiftedSlugs(dialogId));
        if (dialogId > 0) {
            LazerSync.fetch(dialogId, onRemoteChanged);
            for (String slug : LazerSync.getRemote(dialogId)) {
                boolean has = false;
                for (String o : out) {
                    if (o.equalsIgnoreCase(slug)) {
                        has = true;
                        break;
                    }
                }
                if (!has) out.add(slug);
            }
        }
        return out;
    }

    /** Обычные (не NFT) подарки каталога, которые "есть" у dialogId: свои или подаренные мной. */
    public static List<Long> regularIdsFor(int account, long dialogId) {
        final long self = UserConfig.getInstance(account).getClientUserId();
        if (dialogId == 0 || dialogId == self) {
            return LazerConfig.lazerOwnedGiftIds();
        }
        return LazerConfig.lazerGiftedGiftIds(dialogId);
    }

    /** Сколько визуальных подарков (NFT и обычных) показывать в профиле dialogId. */
    public static int visualCount(int account, long dialogId) {
        return slugsFor(account, dialogId, null).size() + regularIdsFor(account, dialogId).size();
    }

    /** Если визуальные подарки есть, а настоящих нет, вкладка "Подарки" в профиле не показывалась бы. Поднимаем счётчик. */
    public static void bumpGiftsCount(int account, org.telegram.tgnet.TLRPC.UserFull userFull) {
        if (userFull == null) return;
        final int visual = visualCount(account, userFull.id);
        if (visual > userFull.stargifts_count) {
            userFull.stargifts_count = visual;
        }
    }

    /** Кладёт уже полученный NFT в кеш, чтобы он сразу показался в профиле. */
    public static void put(String slug, TL_stars.TL_starGiftUnique gift) {
        if (slug != null && gift != null) cache.put(slug.toLowerCase(), gift);
    }

    /** Визуальные записи для вкладки "Подарки" профиля. Ещё не загруженные NFT подгружаются, потом вызывается again. */
    public static ArrayList<TL_stars.SavedStarGift> savedGifts(int account, long dialogId, Runnable again) {
        final ArrayList<TL_stars.SavedStarGift> out = new ArrayList<>();
        final List<String> slugs = slugsFor(account, dialogId, again);
        for (int i = 0; i < slugs.size(); i++) {
            final String slug = slugs.get(i);
            final TL_stars.TL_starGiftUnique unique = getCached(slug);
            if (unique == null) {
                load(account, slug, loaded -> {
                    if (loaded != null && again != null) again.run();
                });
                continue;
            }
            final TL_stars.SavedStarGift saved = new TL_stars.SavedStarGift();
            saved.gift = unique;
            saved.name_hidden = true;
            saved.date = (int) (System.currentTimeMillis() / 1000L);
            saved.saved_id = -(unique.id == 0 ? (i + 1) : Math.abs(unique.id));
            saved.flags |= 2048;
            out.add(saved);
        }
        {
            final StarsController stars = StarsController.getInstance(account);
            stars.loadStarGifts();
            final List<Long> owned = regularIdsFor(account, dialogId);
            for (int i = 0; i < owned.size(); i++) {
                final long giftId = owned.get(i);
                TL_stars.StarGift found = null;
                for (TL_stars.StarGift g : stars.sortedGifts) {
                    if (g.id == giftId) {
                        found = g;
                        break;
                    }
                }
                if (found == null) continue;
                final TL_stars.SavedStarGift saved = new TL_stars.SavedStarGift();
                saved.gift = found;
                saved.date = (int) (System.currentTimeMillis() / 1000L);
                saved.saved_id = -(1000000L + i);
                out.add(saved);
            }
        }
        return out;
    }
}
