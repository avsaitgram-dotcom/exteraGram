package org.telegram.ui.Gifts;

import android.content.Context;
import android.text.TextUtils;

import com.exteragram.messenger.LazerCheckoutActivity;
import com.exteragram.messenger.LazerConfig;
import com.exteragram.messenger.LazerPay;
import com.exteragram.messenger.LazerPayConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.utils.tlutils.AmountUtils;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Stars.LazerGiftMessages;
import org.telegram.ui.Stars.LazerNftCache;

import java.math.BigDecimal;
import java.util.ArrayList;

/**
 * LAZERGRAM: вкладка @LAZERGRAM в окне подарков. Покупка только визуальная:
 * тратятся локальные звёзды и локальный TON, настоящие не списываются.
 */
public class LazerGiftShop {

    /**
     * true, пока открыт маркет NFT из вкладки @LAZERGRAM: кнопка «Купить» в карточке NFT
     * тогда списывает только локальный баланс и не обращается к серверу Telegram.
     */
    public static boolean localMode = false;

    private static boolean isSelf(int account, long dialogId) {
        return dialogId == UserConfig.getInstance(account).getClientUserId();
    }

    private static String title(TL_stars.StarGift gift) {
        return TextUtils.isEmpty(gift.title) ? "Подарок" : gift.title;
    }

    private static void balanceChanged(int account) {
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
    }

    private static String where(int account, long dialogId) {
        return isSelf(account, dialogId)
                ? "Появится в твоём профиле."
                : "Появится в профиле получателя, но только у тебя на устройстве.";
    }

    /** nft = true: нажали ячейку NFT (перепродажа), иначе обычный подарок. */
    public static void onGiftTap(Context ctx, int account, long dialogId, TL_stars.StarGift gift, boolean nft, BulletinFactory bulletins) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        if (!LazerConfig.getLazerLocalStarsEnabled()) {
            bulletins.createErrorBulletin("Включи локальные звёзды в настройках LAZERGRAM").show();
            return;
        }
        if (nft) {
            openNftList(ctx, account, dialogId, gift, bulletins);
        } else {
            buyRegular(ctx, account, dialogId, gift, bulletins);
        }
    }

    private static void buyRegular(Context ctx, int account, long dialogId, TL_stars.StarGift gift, BulletinFactory bulletins) {
        new AlertDialog.Builder(ctx)
                .setTitle(title(gift))
                .setMessage("Цена: " + gift.stars + " локальных звёзд (у тебя: " + LazerConfig.getLazerLocalStars() + ").\n"
                        + (gift.availability_total > 0 ? "Осталось: " + gift.availability_remains + " из " + gift.availability_total + "\n" : "")
                        + "Настоящие звёзды и TON не тратятся.\n" + where(account, dialogId))
                .setPositiveButton("Купить", (d, w) -> {
                    if (gift.stars > LazerConfig.getLazerLocalStars()) {
                        bulletins.createErrorBulletin("Недостаточно локальных звёзд").show();
                        return;
                    }
                    LazerConfig.setLazerLocalStars(LazerConfig.getLazerLocalStars() - gift.stars);
                    if (isSelf(account, dialogId)) {
                        LazerConfig.lazerAddOwnedGift(gift.id);
                    } else {
                        LazerConfig.lazerAddGiftedGift(dialogId, gift.id);
                    }
                    balanceChanged(account);
                    bulletins.createSimpleBulletin(R.raw.contact_check, title(gift) + " куплен (визуально)").show();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private static void openNftList(Context ctx, int account, long dialogId, TL_stars.StarGift gift, BulletinFactory bulletins) {
        final AlertDialog progress = new AlertDialog(ctx, AlertDialog.ALERT_TYPE_SPINNER);
        progress.showDelayed(300);
        final TL_stars.getResaleStarGifts req = new TL_stars.getResaleStarGifts();
        req.gift_id = gift.id;
        req.offset = "";
        req.limit = 30;
        req.sort_by_price = true;
        ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> AndroidUtilities.runOnUIThread(() -> {
            progress.dismiss();
            final ArrayList<TL_stars.TL_starGiftUnique> list = new ArrayList<>();
            if (res instanceof TL_stars.resaleStarGifts) {
                for (TL_stars.StarGift g : ((TL_stars.resaleStarGifts) res).gifts) {
                    if (g instanceof TL_stars.TL_starGiftUnique) list.add((TL_stars.TL_starGiftUnique) g);
                }
            }
            if (list.isEmpty()) {
                bulletins.createErrorBulletin("NFT этой коллекции сейчас не нашлись").show();
                return;
            }
            final CharSequence[] names = new CharSequence[list.size()];
            for (int i = 0; i < list.size(); i++) {
                final TL_stars.TL_starGiftUnique u = list.get(i);
                names[i] = title(u) + " #" + u.num + " · " + priceText(u);
            }
            new AlertDialog.Builder(ctx)
                    .setTitle(title(gift) + ": NFT")
                    .setItems(names, (d, which) -> confirmNft(ctx, account, dialogId, list.get(which), bulletins))
                    .setNegativeButton("Отмена", null)
                    .show();
        }));
    }

    private static long starsPrice(TL_stars.TL_starGiftUnique u) {
        return u.getResellAmount(AmountUtils.Currency.STARS).asDecimal();
    }

    private static long tonNanoPrice(TL_stars.TL_starGiftUnique u) {
        return u.getResellAmount(AmountUtils.Currency.TON).asNano();
    }

    private static String priceText(TL_stars.TL_starGiftUnique u) {
        final long nano = tonNanoPrice(u);
        final String ton = new BigDecimal(nano).movePointLeft(9).stripTrailingZeros().toPlainString() + " TON";
        if (u.resale_ton_only && nano > 0) return ton;
        final long stars = starsPrice(u);
        if (stars > 0) return stars + " ⭐";
        if (nano > 0) return ton;
        return "0 ⭐";
    }

    /** Покупка NFT за локальный баланс. onBought вызывается после успешной (визуальной) покупки. */
    public static void confirmNft(Context ctx, int account, long dialogId, TL_stars.TL_starGiftUnique u, BulletinFactory bulletins) {
        confirmNft(ctx, account, dialogId, u, bulletins, null);
    }

    public static void confirmNft(Context ctx, int account, long dialogId, TL_stars.TL_starGiftUnique u, BulletinFactory bulletins, Runnable onBought) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        // LAZERGRAM: оплата как в настоящем окне, но за локальные звёзды или локальный GRAM
        final BaseFragment host = LaunchActivity.getSafeLastFragment();
        if (LazerPayConfig.getLazerPayEnabled() && host != null) {
            final long stars = u.resale_ton_only ? 0 : starsPrice(u);
            final long nano = tonNanoPrice(u);
            final LazerPay.Request r = new LazerPay.Request();
            r.title = title(u) + " #" + u.num;
            r.subtitle = where(account, dialogId).trim();
            r.stars = stars;
            r.tonNano = nano;
            r.onlyBalance = true;
            r.defaultMethod = stars > 0 ? LazerPay.Method.STARS : LazerPay.Method.TON;
            r.cardAmount = priceText(u);
            r.grantText = "NFT добавлен (локально, на этом устройстве)";
            r.onGrant = () -> {
                LazerNftCache.put(u.slug, u);
                if (isSelf(account, dialogId)) {
                    LazerConfig.lazerAddNftSlug(u.slug);
                } else {
                    LazerConfig.lazerAddGifted(dialogId, u.slug);
                    LazerGiftMessages.sendNft(account, dialogId, u);
                }
                balanceChanged(account);
                if (onBought != null) onBought.run();
            };
            com.exteragram.messenger.LazerPayment.pay(host, r);
            return;
        }
        final StringBuilder info = new StringBuilder();
        info.append("Цена: ").append(priceText(u)).append(" (локальные, настоящие не тратятся).\n");
        if (u.availability_total > 0) {
            info.append("Выпущено: ").append(u.availability_issued).append("/").append(u.availability_total).append("\n");
        }
        info.append(where(account, dialogId));
        new AlertDialog.Builder(ctx)
                .setTitle(title(u) + " #" + u.num)
                .setMessage(info.toString())
                .setPositiveButton("Купить", (d, w) -> {
                    final long stars = starsPrice(u);
                    final long nano = tonNanoPrice(u);
                    final boolean useTon = u.resale_ton_only ? nano > 0 : stars <= 0 && nano > 0;
                    if (!useTon && stars > 0) {
                        if (stars > LazerConfig.getLazerLocalStars()) {
                            bulletins.createErrorBulletin("Недостаточно локальных звёзд").show();
                            return;
                        }
                        LazerConfig.setLazerLocalStars(LazerConfig.getLazerLocalStars() - stars);
                    } else if (useTon) {
                        if (!LazerConfig.getLazerLocalTonEnabled() || nano > LazerConfig.getLazerLocalTonNano()) {
                            bulletins.createErrorBulletin("Недостаточно локального TON (включи его в настройках LAZERGRAM)").show();
                            return;
                        }
                        LazerConfig.setLazerLocalTonNano(LazerConfig.getLazerLocalTonNano() - nano);
                    }
                    LazerNftCache.put(u.slug, u);
                    if (isSelf(account, dialogId)) {
                        LazerConfig.lazerAddNftSlug(u.slug);
                    } else {
                        LazerConfig.lazerAddGifted(dialogId, u.slug);
                        LazerGiftMessages.sendNft(account, dialogId, u);
                    }
                    balanceChanged(account);
                    bulletins.createSimpleBulletin(R.raw.contact_check, "NFT куплен (визуально)").show();
                    if (onBought != null) onBought.run();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    /**
     * Кладёт купленный NFT в "Избранное" как сообщение о подарке (только локально, на сервер не уходит).
     * Сообщение пишется в базу, поэтому остаётся после перезапуска.
     */
    public static void postToSaved(int account, TL_stars.TL_starGiftUnique bought) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        try {
            final long self = UserConfig.getInstance(account).getClientUserId();
            final TL_stars.TL_starGiftUnique gift = LazerNftCache.owned(account, self, bought);

            final TLRPC.TL_messageActionStarGiftUnique action = new TLRPC.TL_messageActionStarGiftUnique();
            action.gift = gift;
            action.saved = true;
            action.name_hidden = true;
            action.peer = MessagesController.getInstance(account).getPeer(self);
            action.saved_id = gift.id;

            final TLRPC.TL_messageService message = new TLRPC.TL_messageService();
            message.id = UserConfig.getInstance(account).getNewMessageId();
            message.local_id = message.id;
            message.date = ConnectionsManager.getInstance(account).getCurrentTime();
            message.dialog_id = self;
            message.out = true;
            message.unread = false;
            message.from_id = MessagesController.getInstance(account).getPeer(self);
            message.peer_id = MessagesController.getInstance(account).getPeer(self);
            message.action = action;

            final ArrayList<TLRPC.Message> toStore = new ArrayList<>();
            toStore.add(message);
            MessagesStorage.getInstance(account).putMessages(toStore, true, true, false, 0, 0, 0);

            final ArrayList<MessageObject> objects = new ArrayList<>();
            objects.add(new MessageObject(account, message, true, true));
            MessagesController.getInstance(account).updateInterfaceWithMessages(self, objects, 0);
        } catch (Throwable e) {
            org.telegram.messenger.FileLog.e(e);
        }
    }
}
