package placeholder;

public final class Adverts {
    private static final Pages.Kind<Live.Advert, Live.AdvertPage> PAGES =
            new Pages.Kind<>(Live.AdvertPage.class, Live.AdvertPage::data, Live.AdvertPage::next, 1000);

    private final Asker asker;

    Adverts(Asker asker) {
        this.asker = asker;
    }

    /** Items that players want to sell or buy now, newest first. Stop showing what isn't in it any more. */
    public Pages<Live.Advert, Live.AdvertPage> all() {
        return new Pages<>(asker, PAGES, "/adverts/v1");
    }
}
