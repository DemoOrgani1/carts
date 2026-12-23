package works.weave.socks.cart.configuration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import works.weave.socks.cart.cart.CartDAO;
import works.weave.socks.cart.entities.Cart;
import works.weave.socks.cart.entities.Item;
import works.weave.socks.cart.item.ItemDAO;
import works.weave.socks.cart.repositories.CartRepository;
import works.weave.socks.cart.repositories.ItemRepository;
import works.weave.socks.cart.entities.Wishlist;
import works.weave.socks.cart.repositories.WishlistRepository;
import works.weave.socks.cart.wishlist.WishlistDAO;

import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Configuration
public class BeanConfiguration {
    @Bean
    @Autowired
    public CartDAO getCartDao(CartRepository cartRepository) {
        return new CartDAO() {
            @Override
            public void delete(Cart cart) {
                cartRepository.delete(cart);
            }

            @Override
            public Cart save(Cart cart) {
                return cartRepository.save(cart);
            }

            @Override
            public List<Cart> findByCustomerId(String customerId) {
                return cartRepository.findByCustomerId(customerId);
            }
        };
    }

    @Bean
    @Autowired
    public ItemDAO getItemDao(ItemRepository itemRepository) {
        return new ItemDAO() {
            @Override
            public Item save(Item item) {
                return itemRepository.save(item);
            }

            @Override
            public void destroy(Item item) {
                itemRepository.delete(item);
            }

            @Override
            public Item findOne(String id) {
                return itemRepository.findById(id).orElse(null);
            }
        };
    }

    /* Wishlists are changed with single atomic updates, never read-modify-write, and there is at most one
     * per customer (unique index), so concurrent requests can't duplicate a wishlist or lose a change. */
    @Bean
    @Autowired
    public WishlistDAO getWishlistDao(WishlistRepository wishlistRepository, MongoTemplate mongoTemplate) {
        mongoTemplate.indexOps(Wishlist.class)
                .ensureIndex(new Index().on("customerId", Sort.Direction.ASC).unique());
        return new WishlistDAO() {
            @Override
            public List<Wishlist.Entry> entries(String customerId) {
                List<Wishlist> found = wishlistRepository.findByCustomerId(customerId);
                return found.isEmpty() ? Collections.emptyList() : found.get(0).contents();
            }

            @Override
            public boolean add(String customerId, String itemId, Date addedAt) {
                // Matches the customer's wishlist only if it doesn't hold the item yet, and pushes it.
                // No wishlist yet: the upsert creates it. If that insert hits the unique index, either a
                // concurrent request just created the wishlist (so try again) or the item is already saved.
                Query notYetSaved = new Query(where("customerId").is(customerId).and("items.itemId").ne(itemId));
                Update push = new Update().push("items", new Wishlist.Entry(itemId, addedAt));
                for (int attempt = 0; attempt < 2; attempt++) {
                    try {
                        UpdateResult result = mongoTemplate.upsert(notYetSaved, push, Wishlist.class);
                        return result.getModifiedCount() > 0 || result.getUpsertedId() != null;
                    } catch (DuplicateKeyException alreadyThere) {
                        // retry once; a second collision means the item is already on the wishlist
                    }
                }
                return false;
            }

            @Override
            public boolean remove(String customerId, String itemId) {
                UpdateResult result = mongoTemplate.updateFirst(new Query(where("customerId").is(customerId)),
                        new Update().pull("items", new Document("itemId", itemId)), Wishlist.class);
                return result.getModifiedCount() > 0;
            }
        };
    }
}
