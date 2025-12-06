package com.g8.productelasticsearch.search.proxy;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.g8.productelasticsearch.document.AbstractDocument;
import com.g8.productelasticsearch.dto.response.BaseResponse;
import com.g8.productelasticsearch.search.SearchFilters;
import com.g8.productelasticsearch.search.SearchMeta;
import com.g8.productelasticsearch.search.converter.Converter;
import com.g8.productelasticsearch.search.query.QueryBuilder;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ElasticSearchProxy<E extends AbstractDocument, T extends BaseResponse> {
    ElasticsearchClient client;
    List<Converter<E, T>> converters;
    Map<Class<E>, Converter<E, T>> converterMap = new HashMap<>();

    public ElasticSearchProxy(ElasticsearchClient client, List<Converter<E, T>> converters) {
        this.client = client;
        this.converters = converters;
        converters.forEach(converter -> converterMap.put(converter.getDocumentClass(), converter));
    }

    public List<T> search(SearchFilters filter, SearchMeta meta, Class<E> documentClass) throws IOException {
        SearchResponse<E> response = client.search(
                QueryBuilder.buildSearchRequest(filter, meta),
                documentClass
        );
        List<E> documents = response.hits().hits().stream().map(Hit::source).toList();
        Converter<E, T> converter = converterMap.get(documentClass);
        return documents.stream().map(converter::toResponse).toList();
    }
}
