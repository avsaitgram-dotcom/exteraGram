package com.exteragram.messenger;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** LAZERGRAM «Тестовая оплата»: модели и чистые функции (без UI). Всё локально. */
public final class LazerPay {

    private LazerPay() {}

    public static final String TEST_NUMBER = "4242424242424242";
    public static final String TEST_EXPIRY = "12/36";
    public static final String TEST_CVV = "000";
    public static final String TEST_3DS = "000";
    public static final int MAX_RECEIPTS = 30;

    public enum Method {
        CARD("Карта"), SBP("СБП"), TON("TON"), STARS("Звёзды");
        public final String title;
        Method(String title) { this.title = title; }
    }

    public enum Style {
        BLACK("LAZER Black"), GLASS("Glass"), TON_BLUE("TON Blue"), GOLD("Gold"), NEON("Neon");
        public final String title;
        Style(String title) { this.title = title; }
        public static Style of(int i) { Style[] v = values(); return v[Math.max(0, Math.min(v.length - 1, i))]; }
    }

    public enum Network {
        AUTO("Авто"), VISA("Visa"), MASTERCARD("Mastercard"), MIR("МИР");
        public final String title;
        Network(String title) { this.title = title; }
        public static Network of(int i) { Network[] v = values(); return v[Math.max(0, Math.min(v.length - 1, i))]; }
    }

    /** Что покупаем. onGrant вызывается один раз на UI-потоке сразу после успешной тестовой оплаты. */
    public static class Request {
        public String title = "LAZERGRAM";
        public String subtitle = "";
        /** Подпись суммы для способов «Карта» и «СБП». */
        public String cardAmount = "";
        /** Цена в локальных звёздах; 0 = способ «Звёзды» недоступен. */
        public long stars;
        /** Цена в нано-TON; 0 = способ «TON» недоступен. */
        public long tonNano;
        /** Что показать после выдачи, например «NFT добавлен в профиль». */
        public String grantText = "";
        public Runnable onGrant;
        /** Какой способ выбран при открытии. */
        public Method defaultMethod = Method.CARD;
        /** true: только «Звёзды» и «TON» (локальный баланс), без «Карта» и «СБП». Для покупки NFT. */
        public boolean onlyBalance;
    }

    public static class Receipt {
        public String id = "";
        public long time;
        public String last4 = "";
        public String expiry = "";
        public String amount = "";
        public String title = "";
        public String method = "";
    }

    // ---------- деньги и тенге ----------

    /** Условная цена звезды в USD (только для подписей). */
    public static final double STAR_USD = 0.02;

    public static String groups(long v) {
        return String.format(Locale.US, "%,d", v).replace(',', '\u00A0');
    }

    /** 18000.0 USD -> «8 190 000 ₸» по курсу из настроек. */
    public static String kzt(double usd) {
        final int rate = Math.max(1, LazerPayConfig.getLazerPayKztRate());
        return groups(Math.round(usd * rate)) + " \u20B8";
    }

    public static String starsKzt(long stars) {
        return kzt(stars * STAR_USD);
    }

    /** «50 000 ⭐ · 450 000 ₸» для списков покупки. */
    public static String starsPackLabel(long stars) {
        return groups(stars) + " \u2B50  \u00B7  " + starsKzt(stars);
    }

    /** Шестизначный код авторизации для чека, стабильный для одного ID. */
    public static String authCode(String receiptId) {
        return String.format(Locale.US, "%06d", Math.abs(receiptId.hashCode()) % 1_000_000);
    }

    // ---------- карта ----------

    public static String digits(CharSequence s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) if (Character.isDigit(s.charAt(i))) sb.append(s.charAt(i));
        return sb.toString();
    }

    /** 4242424242424242 -> 4242 4242 4242 4242 */
    public static String formatNumber(String digits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digits.length() && i < 16; i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    /** 1236 -> 12/36, 123 -> 12/3, 12 -> 12. Слэш появляется только после двух цифр и третьей цифры. */
    public static String formatExpiry(String digits) {
        if (digits.length() > 4) digits = digits.substring(0, 4);
        return digits.length() <= 2 ? digits : digits.substring(0, 2) + "/" + digits.substring(2);
    }

    public static boolean luhn(String number) {
        int sum = 0;
        boolean alt = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int d = number.charAt(i) - '0';
            if (d < 0 || d > 9) return false;
            if (alt) { d *= 2; if (d > 9) d -= 9; }
            sum += d;
            alt = !alt;
        }
        return number.length() > 0 && sum % 10 == 0;
    }

    public static Network detectNetwork(String digits) {
        if (digits.isEmpty()) return Network.VISA;
        if (digits.startsWith("220") && digits.length() >= 4 && digits.charAt(3) >= '0' && digits.charAt(3) <= '4') return Network.MIR;
        if (digits.startsWith("4")) return Network.VISA;
        if (digits.length() >= 2) {
            int p2 = Integer.parseInt(digits.substring(0, 2));
            if (p2 >= 51 && p2 <= 55) return Network.MASTERCARD;
        }
        if (digits.length() >= 4) {
            int p4 = Integer.parseInt(digits.substring(0, 4));
            if (p4 >= 2221 && p4 <= 2720) return Network.MASTERCARD;
        }
        return Network.VISA;
    }

    /** Возвращает текст ошибки или null. Проверяет формат, Luhn, срок и то, что карта тестовая. */
    public static String validate(String number, String expiry, String cvv) {
        final String n = digits(number);
        if (n.length() != 16) return "Введи 16 цифр номера карты";
        if (!luhn(n)) return "Номер карты не прошёл проверку";
        if (!TEST_NUMBER.equals(n)) return "Принимается только тестовая карта 4242 4242 4242 4242. Настоящие карты вводить не нужно";
        final String e = digits(expiry);
        if (e.length() != 4) return "Введи срок в формате ММ/ГГ";
        final int mm = Integer.parseInt(e.substring(0, 2));
        final int yy = 2000 + Integer.parseInt(e.substring(2));
        if (mm < 1 || mm > 12) return "Месяц должен быть от 01 до 12";
        final Calendar now = Calendar.getInstance();
        if (yy < now.get(Calendar.YEAR) || (yy == now.get(Calendar.YEAR) && mm < now.get(Calendar.MONTH) + 1)) return "Срок действия карты истёк";
        if (!TEST_EXPIRY.equals(formatExpiry(e))) return "Для тестовой карты срок 12/36";
        final String c = digits(cvv);
        if (c.length() != 3) return "CVV: 3 цифры";
        if (!TEST_CVV.equals(c)) return "Для тестовой карты CVV 000";
        return null;
    }

    // ---------- чеки ----------

    private static final SecureRandom RANDOM = new SecureRandom();

    public static String newReceiptId() {
        final String alphabet = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ";
        final StringBuilder sb = new StringBuilder("LAZER-");
        for (int i = 0; i < 6; i++) sb.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        return sb.toString();
    }

    public static String formatDate(long time) {
        return new SimpleDateFormat("dd.MM.yyyy HH:mm", new Locale("ru")).format(new Date(time));
    }

    private static String clean(String v) {
        return v == null ? "" : v.replace('\t', ' ').replace('\n', ' ').trim();
    }

    public static List<Receipt> loadReceipts() {
        final ArrayList<Receipt> out = new ArrayList<>();
        final String raw = LazerPayConfig.getLazerPayReceipts();
        if (raw.isEmpty()) return out;
        for (String line : raw.split("\n")) {
            final String[] p = line.split("\t", -1);
            if (p.length < 7) continue;
            final Receipt r = new Receipt();
            r.id = p[0];
            try { r.time = Long.parseLong(p[1]); } catch (NumberFormatException e) { continue; }
            r.last4 = p[2]; r.expiry = p[3]; r.amount = p[4]; r.title = p[5]; r.method = p[6];
            out.add(r);
        }
        return out;
    }

    private static void saveReceipts(List<Receipt> list) {
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size() && i < MAX_RECEIPTS; i++) {
            final Receipt r = list.get(i);
            if (sb.length() > 0) sb.append('\n');
            sb.append(clean(r.id)).append('\t').append(r.time).append('\t').append(clean(r.last4)).append('\t')
                    .append(clean(r.expiry)).append('\t').append(clean(r.amount)).append('\t')
                    .append(clean(r.title)).append('\t').append(clean(r.method));
        }
        LazerPayConfig.setLazerPayReceipts(sb.toString());
    }

    /** Новые сверху, максимум 30. Хранятся только последние 4 цифры и срок. */
    public static void addReceipt(Receipt r) {
        final List<Receipt> list = loadReceipts();
        list.add(0, r);
        saveReceipts(list);
    }

    public static void clearReceipts() {
        LazerPayConfig.setLazerPayReceipts("");
    }
}
