package uz.osonmarket.payment;

import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/hamyon-payment-reviews")
class AdminHamyonPaymentReviewController {
    private final HamyonPaymentQueue queue;

    AdminHamyonPaymentReviewController(HamyonPaymentQueue queue) {
        this.queue = queue;
    }

    @GetMapping
    public ResponseEntity<List<HamyonPaymentQueue.Review>> list(@RequestParam(name = "after", defaultValue = "0") long after,
                                             @RequestParam(name = "limit", defaultValue = "50") int limit) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(queue.adminReviews(Math.max(0, after), Math.min(100, Math.max(1, limit))));
    }
}
