package uz.osonmarket.catalog.favorite;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FavoriteService {

    private final FavoriteRepository repository;

    public FavoriteService(FavoriteRepository repository) {
        this.repository = repository;
    }

    private void requireUser(UUID userId) {
        if (userId == null || !repository.userExists(userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    @Transactional(readOnly = true)
    public List<UUID> list(UUID userId) {
        requireUser(userId);
        return repository.findAll(userId);
    }

    @Transactional(readOnly = true)
    public FavoriteState status(UUID userId, UUID productId) {
        requireUser(userId);

        return new FavoriteState(
            productId,
            repository.exists(userId, productId)
        );
    }

    @Transactional
    public FavoriteState add(UUID userId, UUID productId) {
        requireUser(userId);

        if (!repository.productExists(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        repository.add(userId, productId);
        return new FavoriteState(productId, true);
    }

    @Transactional
    public FavoriteState remove(UUID userId, UUID productId) {
        requireUser(userId);
        repository.remove(userId, productId);
        return new FavoriteState(productId, false);
    }

    public record FavoriteState(
        UUID productId,
        boolean favorite
    ) {}
}
