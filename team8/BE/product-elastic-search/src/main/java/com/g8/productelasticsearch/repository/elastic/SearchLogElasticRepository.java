package com.g8.productelasticsearch.repository.elastic;

import com.g8.productelasticsearch.document.SearchLogDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SearchLogElasticRepository extends ElasticsearchRepository<SearchLogDocument, String> {

}
