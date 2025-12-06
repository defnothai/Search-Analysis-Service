package com.g8.productelasticsearch.search.converter;

import com.g8.productelasticsearch.document.AbstractDocument;
import com.g8.productelasticsearch.dto.response.BaseResponse;

public interface Converter<E extends AbstractDocument, T extends BaseResponse> {
    T toResponse(E document);
    Class<E> getDocumentClass();
}
