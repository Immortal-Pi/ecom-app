package com.ecommerce.order.client;

import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class UserClient {
    private final RestClient restClient;

    public UserClient(@Value("${services.user.url}") String baseUrl){
        this.restClient=RestClient.builder().baseUrl(baseUrl).build();
    }

    public boolean userExists(Long userId){
        try{
            restClient.get()
                    .uri("/api/users/{id}",userId)
                    .retrieve()
                    .toBodilessEntity(); // only the status matters
            return true;
        } catch (HttpClientErrorException.NotFound e){
            return false;                // the user service said 404
        }
    }
}
