package com.exteragram.messenger;

public final class PurchaseRequest {
    public enum Type { PREMIUM, STARS_TOPUP, GIFT, NFT, FRAGMENT_USERNAME, BOT_INVOICE, BOOST, PAID_REACTION, PAID_MEDIA, OTHER }
    public enum Currency { XTR, GRAM, TON, GOOGLE_PLAY }

    public final Type type;
    /** Звёзды для XTR, нано-единицы для GRAM/TON. */
    public final long amount;
    public final Currency currency;
    /** Название для экрана и чека. */
    public final String payload;
    /** true: списывать только звёзды или только GRAM (пополнение другой валюты). */
    public boolean nativeOnly;

    public PurchaseRequest(Type type, long amount, Currency currency, String payload) {
        this.type = type;
        this.amount = amount;
        this.currency = currency;
        this.payload = payload == null ? "" : payload;
    }
}
