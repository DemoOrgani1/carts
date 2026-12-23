package works.weave.socks.cart.repositories;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringRunner;
import works.weave.socks.cart.configuration.BeanConfiguration;
import works.weave.socks.cart.entities.Wishlist;
import works.weave.socks.cart.wishlist.WishlistDAO;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Against a real Mongo (like ITCartRepository): mapping round-trip and the atomic add/remove. */
@RunWith(SpringRunner.class)
@ContextConfiguration
public class ITWishlistDAO {
    @Autowired
    private WishlistDAO wishlistDAO;

    @Autowired
    private WishlistRepository wishlistRepository;

    @Before
    public void removeAllData() {
        wishlistRepository.deleteAll();
    }

    @Test
    public void roundTripsEntries() {
        Date when = new Date(123456789L);
        assertTrue(wishlistDAO.add("customer", "sock-1", when));
        List<Wishlist.Entry> entries = wishlistDAO.entries("customer");
        assertEquals(1, entries.size());
        assertEquals("sock-1", entries.get(0).itemId);
        assertNotNull(entries.get(0).addedAt);
        assertEquals(when.getTime(), entries.get(0).addedAt.getTime());
    }

    @Test
    public void addIsIdempotentAndRemoveWorks() {
        assertTrue(wishlistDAO.add("customer", "sock-1", new Date()));
        assertFalse(wishlistDAO.add("customer", "sock-1", new Date()));
        assertTrue(wishlistDAO.add("customer", "sock-2", new Date()));
        assertTrue(wishlistDAO.remove("customer", "sock-1"));
        assertFalse(wishlistDAO.remove("customer", "sock-1"));
        assertFalse(wishlistDAO.remove("nobody", "sock-1"));
        assertEquals(1, wishlistDAO.entries("customer").size());
        assertEquals(1, wishlistRepository.count());
    }

    @Test
    public void concurrentAddsKeepOneWishlistAndEveryItem() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Boolean>> adds = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                final String itemId = "sock-" + (i % 8); // each sock saved twice, all at once
                adds.add(() -> wishlistDAO.add("racer", itemId, new Date()));
            }
            int added = 0;
            for (Future<Boolean> result : pool.invokeAll(adds)) {
                if (result.get()) {
                    added++;
                }
            }
            assertEquals(8, added);
            assertEquals(1, wishlistRepository.findByCustomerId("racer").size());
            assertEquals(8, wishlistDAO.entries("racer").size());
        } finally {
            pool.shutdownNow();
        }
    }

    @Configuration
    @EnableAutoConfiguration
    @Import(BeanConfiguration.class)
    static class Config {
    }
}
