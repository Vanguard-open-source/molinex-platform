package com.molinex.platform.commercial.infrastructure.integration.stripe;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import java.net.URI;

@Component @ConfigurationProperties(prefix="molinex.payments.stripe") @Getter @Setter
public class StripePaymentProperties {
    public static final String API_VERSION="2025-06-30.basil";
    private boolean enabled;
    private String secretKey="";
    private String webhookSecret="";
    private String successUrl="";
    private String cancelUrl="";
    @PostConstruct public void validate() {
        if(!enabled)return;
        if(!(secretKey.startsWith("sk_test_") || secretKey.startsWith("rk_test_") || secretKey.startsWith("rkcs_test_")) || !webhookSecret.startsWith("whsec_"))
            throw new IllegalArgumentException("validation.payment.sandbox-configuration");
        validateUrl(successUrl);validateUrl(cancelUrl);
    }
    private void validateUrl(String value) {
        try {
            var uri=URI.create(value);
            boolean local="http".equals(uri.getScheme()) && ("localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost()));
            if((!"https".equals(uri.getScheme()) && !local) || uri.getHost()==null || uri.getUserInfo()!=null || uri.getFragment()!=null)
                throw new IllegalArgumentException();
        } catch(RuntimeException ex) { throw new IllegalArgumentException("validation.payment.return-url"); }
    }
}
