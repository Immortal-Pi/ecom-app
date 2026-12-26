package com.ecommerce.order.client;

import com.ecommerce.order.dto.ProductDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
public class ProductClient {
    private final RestClient restClient;

    public ProductClient(@Value("${services.product.url}") String baseUrl){
        this.restClient=RestClient.builder().baseUrl(baseUrl).build();
    }

    public Optional<ProductDTO> getProduct(Long productId){
        try{
            return Optional.ofNullable(restClient.get()
                    .uri("/api/products/{id}",productId)
                    .retrieve()
                    .body(ProductDTO.class));
        }catch (HttpClientErrorException.NotFound e){
            return Optional.empty();
        }
    }

    public boolean reduceStock(Long productId, Integer quantity){
        try{
            restClient.post()
                    .uri("/api/products/{id}/reduce-stock?quantity={q}",productId,quantity)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        }catch (HttpClientErrorException.Conflict e){
            return false;
        }
    }

    public void restoreStock(Long productId, Integer quantity){
        restClient.post()
                .uri("/api/products/{id}/restore-stock?quantity={q}",productId,quantity)
                .retrieve()
                .toBodilessEntity();
    }
}
