package com.dangtiendat.eshop.ai;

import com.dangtiendat.eshop.catalog.ProductView;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.*;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CatalogIndexTest {
    VectorStore vectors = mock(VectorStore.class);
    CatalogSnapshots catalog = mock(CatalogSnapshots.class);
    CatalogIndex index = new CatalogIndex(vectors, catalog);
    ProductView live = new ProductView(1L, "Live product", "Current description", new BigDecimal("299000"), 5, 1L, "Desk");

    @Test void retrievalUsesLiveRowsAndIgnoresMissingInactiveOrMalformedMetadata() {
        when(vectors.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc("1"), doc("2"), doc("invalid"), doc("-1"), doc("1")));
        when(catalog.current(anyCollection())).thenReturn(List.of(live));
        assertThat(index.retrieve("budget desk")).containsExactly(live);
        verify(catalog).current(new LinkedHashSet<>(List.of(1L, 2L)));
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test void reindexUsesStableIdsAndDoesNotDeleteThePreviousIndex() {
        when(catalog.indexable()).thenReturn(List.of(live));
        assertThat(index.rebuild()).isEqualTo(1);
        assertThat(index.rebuild()).isEqualTo(1);
        ArgumentCaptor<List<Document>> batches = ArgumentCaptor.forClass((Class) List.class);
        verify(vectors, times(2)).add(batches.capture());
        assertThat(batches.getAllValues().get(0).get(0).getId()).isEqualTo(batches.getAllValues().get(1).get(0).getId());
        verifyNoMoreInteractions(vectors);
    }
    Document doc(String id) { return Document.builder().text("Stale name and price are not used").metadata(Map.of("productId", id)).build(); }
}
