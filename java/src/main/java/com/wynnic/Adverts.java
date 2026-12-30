package com.wynnic;

public final class Adverts {
    private static final Pages.Kind<Live.AdvertV2, Live.AdvertV2Page> PAGES =
            new Pages.Kind<>(Live.AdvertV2Page.class, Live.AdvertV2Page::data, Live.AdvertV2Page::next, 1000);

    private static final Pages.Kind<Live.AdvertV2WithPlayer, Live.AdvertV2WithPlayerPage> WITH_PLAYERS =
            new Pages.Kind<>(Live.AdvertV2WithPlayerPage.class, Live.AdvertV2WithPlayerPage::data, Live.AdvertV2WithPlayerPage::next, 1000, true);

    private static final Pages.Kind<Live.Advert, Live.AdvertPage> OLD_PAGES =
            new Pages.Kind<>(Live.AdvertPage.class, Live.AdvertPage::data, Live.AdvertPage::next, 1000);

    private static final Pages.Kind<Live.AdvertWithPlayer, Live.AdvertWithPlayerPage> OLD_WITH_PLAYERS =
            new Pages.Kind<>(Live.AdvertWithPlayerPage.class, Live.AdvertWithPlayerPage::data, Live.AdvertWithPlayerPage::next, 1000, true);

    private final Asker asker;

    Adverts(Asker asker) {
        this.asker = asker;
    }

    /**
     * Items that players want to sell or buy now, newest first. Stop showing what isn't in it any more.
     * <b>Read {@code priceFor()} before you show a {@code price()}:</b> it can be for one of them, or for all of {@code amount()} together. It is null when the advert is open to offers.
     * {@link ItemPictures#advert(Live.AdvertV2)} draws one.
     */
    public Pages<Live.AdvertV2, Live.AdvertV2Page> now() {
        return new Pages<>(asker, PAGES, "/adverts/v2");
    }

    /** The same, with who posted them. It needs a secret key, so it is only for your own server. Delete a name as soon as its advert isn't in it any more. */
    public Pages<Live.AdvertV2WithPlayer, Live.AdvertV2WithPlayerPage> nowWithPlayers() {
        return new Pages<>(asker, WITH_PLAYERS, "/adverts/v2/with-players");
    }

    /**
     * Only the adverts for one item that have a price and that nobody has reserved. Here, {@code price()} is always for one.
     *
     * @deprecated Use {@link #now}, and read its {@code priceFor()}: a price can be for several there, or null. This stops working on 2027-03-31.
     */
    @Deprecated(since = "0.1.3")
    public Pages<Live.Advert, Live.AdvertPage> all() {
        return new Pages<>(asker, OLD_PAGES, "/adverts/v1");
    }

    /**
     * The adverts of {@code all}, with who posted them. It needs a secret key. The rules of {@link #nowWithPlayers} count here too.
     *
     * @deprecated Use {@link #nowWithPlayers}, and read its {@code priceFor()}: a price can be for several there, or null. This stops working on 2027-03-31.
     */
    @Deprecated(since = "0.1.3")
    public Pages<Live.AdvertWithPlayer, Live.AdvertWithPlayerPage> withPlayers() {
        return new Pages<>(asker, OLD_WITH_PLAYERS, "/adverts/v1/with-players");
    }
}
