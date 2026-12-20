package uz.osonmarket.payment.hamyon.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import uz.osonmarket.payment.hamyon.client.HamyonClient;

@Configuration
public class HamyonV2Config {

    @Bean
    public HamyonClient hamyonV2Client(
            ObjectMapper mapper) {

        return new HamyonClient(mapper);
    }
}