package works.weave.socks.cart.controllers;

import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import works.weave.socks.cart.entities.Wishlist;
import works.weave.socks.cart.wishlist.WishlistDAO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * A customer's wishlist: socks saved for later.
 *
 * GET    /wishlists/{customerId}                 -> entries, newest first ([] when none)
 * PUT    /wishlists/{customerId}/items/{itemId}  -> 201 when added, 200 when it was already saved
 * DELETE /wishlists/{customerId}/items/{itemId}  -> 202, also when it was not there (a retried move is harmless)
 *
 * Like /carts, this trusts the customer id it is given; the front-end only ever passes the logged-in customer's.
 */
@RestController
@RequestMapping(path = "/wishlists/{customerId:.*}")
public class WishlistController {
    private final Logger LOG = getLogger(getClass());

    @Autowired
    private WishlistDAO wishlistDAO;

    @ResponseStatus(HttpStatus.OK)
    @RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE, method = RequestMethod.GET)
    public List<Wishlist.Entry> get(@PathVariable String customerId) {
        // Entries are appended as they are saved, so newest first is the stored order reversed
        // (no tie-breaking problem when two were saved in the same millisecond).
        List<Wishlist.Entry> entries = new ArrayList<>(wishlistDAO.entries(customerId));
        Collections.reverse(entries);
        return entries;
    }

    @RequestMapping(value = "/items/{itemId:.*}", method = RequestMethod.PUT)
    public ResponseEntity<Void> add(@PathVariable String customerId, @PathVariable String itemId) {
        if (!wishlistDAO.add(customerId, itemId, new Date())) {
            return new ResponseEntity<>(HttpStatus.OK);
        }
        LOG.debug("Saved item to wishlist for customer: " + customerId + ", " + itemId);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @ResponseStatus(HttpStatus.ACCEPTED)
    @RequestMapping(value = "/items/{itemId:.*}", method = RequestMethod.DELETE)
    public void remove(@PathVariable String customerId, @PathVariable String itemId) {
        if (wishlistDAO.remove(customerId, itemId)) {
            LOG.debug("Removed item from wishlist for customer: " + customerId + ", " + itemId);
        }
    }
}
