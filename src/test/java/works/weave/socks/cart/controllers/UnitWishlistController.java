package works.weave.socks.cart.controllers;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import works.weave.socks.cart.entities.Wishlist;
import works.weave.socks.cart.wishlist.WishlistDAO;

import java.util.Date;
import java.util.List;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.collection.IsCollectionWithSize.hasSize;
import static org.hamcrest.collection.IsEmptyCollection.empty;
import static org.junit.Assert.assertThat;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration
public class UnitWishlistController {

    @Autowired
    private WishlistController wishlistController;

    @Autowired
    private WishlistDAO wishlistDAO;

    @Test
    public void emptyWhenNothingSaved() {
        assertThat(wishlistController.get("customerNothing"), is(empty()));
    }

    @Test
    public void shouldAddItem() {
        String customerId = "customerAdd";
        assertThat(wishlistController.add(customerId, "sock-1").getStatusCode(), is(HttpStatus.CREATED));
        List<Wishlist.Entry> entries = wishlistController.get(customerId);
        assertThat(entries, is(hasSize(1)));
        assertThat(entries.get(0).itemId, is(equalTo("sock-1")));
    }

    @Test
    public void addingTwiceKeepsOneEntry() {
        String customerId = "customerDuplicate";
        wishlistController.add(customerId, "sock-1");
        assertThat(wishlistController.add(customerId, "sock-1").getStatusCode(), is(HttpStatus.OK));
        assertThat(wishlistController.get(customerId), is(hasSize(1)));
    }

    @Test
    public void listsNewestFirst() {
        String customerId = "customerOrder";
        wishlistDAO.add(customerId, "older", new Date(1000));
        wishlistDAO.add(customerId, "newer", new Date(2000));
        List<Wishlist.Entry> entries = wishlistController.get(customerId);
        assertThat(entries.get(0).itemId, is(equalTo("newer")));
        assertThat(entries.get(1).itemId, is(equalTo("older")));
    }

    @Test
    public void listsNewestFirstEvenWhenSavedInTheSameMillisecond() {
        String customerId = "customerSameInstant";
        Date now = new Date(5000);
        wishlistDAO.add(customerId, "first", now);
        wishlistDAO.add(customerId, "second", now);
        List<Wishlist.Entry> entries = wishlistController.get(customerId);
        assertThat(entries.get(0).itemId, is(equalTo("second")));
        assertThat(entries.get(1).itemId, is(equalTo("first")));
    }

    @Test
    public void shouldRemoveItem() {
        String customerId = "customerRemove";
        wishlistController.add(customerId, "sock-1");
        wishlistController.add(customerId, "sock-2");
        wishlistController.remove(customerId, "sock-1");
        List<Wishlist.Entry> entries = wishlistController.get(customerId);
        assertThat(entries, is(hasSize(1)));
        assertThat(entries.get(0).itemId, is(equalTo("sock-2")));
    }

    @Test
    public void removingMissingItemIsHarmless() {
        wishlistController.remove("customerNoList", "sock-1");
        wishlistController.add("customerMissing", "sock-1");
        wishlistController.remove("customerMissing", "sock-9");
        assertThat(wishlistController.get("customerNoList"), is(empty()));
        assertThat(wishlistController.get("customerMissing"), is(hasSize(1)));
    }

    @Test
    public void wishlistsAreSeparatePerCustomer() {
        wishlistController.add("customerA", "sock-1");
        assertThat(wishlistController.get("customerB"), is(empty()));
    }

    @Configuration
    static class WishlistControllerTestConfiguration {
        @Bean
        public WishlistController wishlistController() {
            return new WishlistController();
        }

        @Bean
        public WishlistDAO wishlistDAO() {
            return new WishlistDAO.Fake();
        }
    }
}
