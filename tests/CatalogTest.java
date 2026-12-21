package ru.serost.panel;

public class CatalogTest {
    public static void main(String[] args) {
        assert Catalog.COUNTRIES.length == Catalog.TAGS.length;
        for (int i=0; i<Catalog.TAGS.length; i++) assert Catalog.country(Catalog.TAGS[i]) == i;
        assert Catalog.country("unknown") == 0;
        assert "https://www.tiktok.com/@cat_1".equals(Catalog.profile(" @cat_1 "));
        for (String invalid : new String[]{"", "..", "@", "a.", "a/b", "a?b", "https://example.com", "a b", "@@name", "1234567890123456789012345"})
            assert Catalog.profile(invalid) == null : invalid;
        System.out.println("Catalog OK");
    }
}
