package ru.serost.panel;

final class Catalog {
    static final String[] COUNTRIES = {
        "Россия", "Казахстан", "Беларусь", "США", "Япония", "Южная Корея",
        "Германия", "Франция", "Бразилия", "Турция"
    };
    static final String[] TAGS = {
        "россия", "қазақстан", "беларусь", "usa", "日本", "대한민국",
        "deutschland", "france", "brasil", "türkiye"
    };
    static final String LOGIN = "https://www.tiktok.com/login";
    static final String HOME = "https://www.tiktok.com/";
    static String profile(String handle) {
        String name = handle.trim().replaceFirst("^@", "");
        if (!name.matches("[a-zA-Z0-9._]{1,24}") || name.endsWith(".")) return null;
        return HOME + "@" + name;
    }
    static int country(String tag) {
        for (int i = 0; i < TAGS.length; i++) if (TAGS[i].equals(tag)) return i;
        return 0;
    }
    private Catalog() {}
}
