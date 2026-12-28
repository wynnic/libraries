package placeholder;

public final class Adverts {
    private static final Pages.Kind<Live.Advert, Live.AdvertPage> PAGES =
            new Pages.Kind<>(Live.AdvertPage.class, Live.AdvertPage::data, Live.AdvertPage::next, 1000);

    private static final Pages.Kind<Live.AdvertWithPlayer, Live.AdvertWithPlayerPage> WITH_PLAYERS =
            new Pages.Kind<>(Live.AdvertWithPlayerPage.class, Live.AdvertWithPlayerPage::data, Live.AdvertWithPlayerPage::next, 1000, true);

    private final Asker asker;

    Adverts(Asker asker) {
        this.asker = asker;
    }

    /** Items that players want to sell or buy now, newest first. Stop showing what isn't in it any more. */
    public Pages<Live.Advert, Live.AdvertPage> all() {
        return new Pages<>(asker, PAGES, "/adverts/v1");
    }

    /** The same, with who posted them. It needs a secret key, so it is only for your own server. Delete a name as soon as its advert isn't in it any more. */
    public Pages<Live.AdvertWithPlayer, Live.AdvertWithPlayerPage> withPlayers() {
        return new Pages<>(asker, WITH_PLAYERS, "/adverts/v1/with-players");
    }
}
