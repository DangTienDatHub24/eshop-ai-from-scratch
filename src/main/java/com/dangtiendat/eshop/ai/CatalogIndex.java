package com.dangtiendat.eshop.ai;

import com.dangtiendat.eshop.catalog.ProductView;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @Profile("ai")
public class CatalogIndex {
    private final VectorStore vectors;
    private final CatalogSnapshots catalog;
    public CatalogIndex(VectorStore vectors, CatalogSnapshots catalog) { this.vectors = vectors; this.catalog = catalog; }

    public synchronized int rebuild() {
        List<ProductView> products = catalog.indexable();
        for (int start = 0; start < products.size(); start += 20) {
            List<Document> batch = products.subList(start, Math.min(start + 20, products.size())).stream().map(product ->
                    Document.builder().id(UUID.nameUUIDFromBytes(("eshop-product-" + product.id()).getBytes(StandardCharsets.UTF_8)).toString())
                            .text(product.name() + "\n" + product.categoryName() + "\n" + product.description())
                            .metadata(Map.of("kind", "product", "productId", product.id().toString())).build()).toList();
            // Stable IDs upsert documents; a failed batch does not erase the previous index.
            vectors.add(batch);
        }
        return products.size();
    }

    public List<ProductView> retrieve(String question) {
        var documents = vectors.similaritySearch(SearchRequest.builder().query(question).topK(8)
                .filterExpression("kind == 'product'").build());
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        if (documents != null) for (Document document : documents) {
            try {
                long id = Long.parseLong(String.valueOf(document.getMetadata().get("productId")));
                if (id > 0) ids.add(id);
            } catch (NumberFormatException ignored) { /* Ignore malformed external metadata. */ }
        }
        var live = catalog.current(ids).stream().collect(Collectors.toMap(ProductView::id, Function.identity()));
        // Prices, stock and active status always come from the current business database.
        return ids.stream().filter(live::containsKey).limit(5).map(live::get).toList();
    }
}
