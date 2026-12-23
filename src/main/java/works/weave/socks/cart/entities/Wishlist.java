package works.weave.socks.cart.entities;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import javax.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Socks a customer has saved for later. Entries hold only the catalogue id and when it was saved:
 * name, price and stock always come from the catalogue, so they are never stale here.
 */
@Document
public class Wishlist {
    @NotNull
    public String customerId; // Public, like Cart.customerId.
    @Id
    private String id;
    private List<Entry> items = new ArrayList<>();

    public Wishlist(String customerId) {
        this.customerId = customerId;
    }

    public Wishlist() {
        this(null);
    }

    public List<Entry> contents() {
        return items;
    }

    public boolean contains(String itemId) {
        return items.stream().anyMatch(e -> e.itemId.equals(itemId));
    }

    /** Adds the item unless it is already there. Returns true when it was added. */
    public boolean add(String itemId) {
        if (contains(itemId)) {
            return false;
        }
        items.add(new Entry(itemId, new Date()));
        return true;
    }

    /** Removes the item if it is there. Returns true when it was removed. */
    public boolean remove(String itemId) {
        return items.removeIf(e -> e.itemId.equals(itemId));
    }

    @Override
    public String toString() {
        return "Wishlist{" +
                "id='" + id + '\'' +
                ", customerId='" + customerId + '\'' +
                ", items=" + items +
                '}';
    }

    public static class Entry {
        @NotNull
        public String itemId;
        public Date addedAt;

        public Entry(String itemId, Date addedAt) {
            this.itemId = itemId;
            this.addedAt = addedAt;
        }

        public Entry() {
            this(null, null);
        }

        @Override
        public String toString() {
            return "Entry{itemId='" + itemId + "', addedAt=" + addedAt + '}';
        }
    }
}
