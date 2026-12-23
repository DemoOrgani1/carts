package works.weave.socks.cart.wishlist;

import works.weave.socks.cart.entities.Wishlist;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wishlist storage. Adds and removes are single atomic operations (no read-modify-write), so two requests
 * for the same customer at once can neither create a second wishlist nor lose each other's change.
 */
public interface WishlistDAO {
    /** The customer's entries in the order they were saved, oldest first; empty when none. */
    List<Wishlist.Entry> entries(String customerId);

    /** Saves the item unless it is already there. Returns true when it was added. */
    boolean add(String customerId, String itemId, Date addedAt);

    /** Removes the item if it is there. Returns true when it was removed. */
    boolean remove(String customerId, String itemId);

    class Fake implements WishlistDAO {
        private final Map<String, Wishlist> store = new HashMap<>();

        @Override
        public synchronized List<Wishlist.Entry> entries(String customerId) {
            Wishlist wishlist = store.get(customerId);
            return wishlist != null ? new ArrayList<>(wishlist.contents()) : Collections.emptyList();
        }

        @Override
        public synchronized boolean add(String customerId, String itemId, Date addedAt) {
            Wishlist wishlist = store.computeIfAbsent(customerId, Wishlist::new);
            if (wishlist.contains(itemId)) {
                return false;
            }
            wishlist.contents().add(new Wishlist.Entry(itemId, addedAt));
            return true;
        }

        @Override
        public synchronized boolean remove(String customerId, String itemId) {
            Wishlist wishlist = store.get(customerId);
            return wishlist != null && wishlist.remove(itemId);
        }
    }
}
