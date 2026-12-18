package com.paylink.billerintegration.adapter;
import org.springframework.beans.factory.annotation.Value; import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty; import org.springframework.stereotype.Component; import org.springframework.web.client.RestClient;
@Component @ConditionalOnProperty(name="paylink.billers.electroco-api-version",havingValue="1",matchIfMissing=true)
public class ElectroCoV1Adapter extends ElectroCoAdapter { public ElectroCoV1Adapter(RestClient.Builder builder,@Value("${paylink.billers.electroco-url:http://electroco:8091}") String url){super(builder,url);} }
