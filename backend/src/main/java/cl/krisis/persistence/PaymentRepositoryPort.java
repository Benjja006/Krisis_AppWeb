package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import java.util.List;

/** Payment-method and transaction boundary. Checkout remains demonstrative and does not process real charges. */
public interface PaymentRepositoryPort {
    List<PaymentMethodDto> getPaymentMethods(String userId);
    List<PaymentTransactionDto> getTransactions(String userId);
    DemoCheckoutResponse checkoutDemo(String userId, DemoCheckoutRequest request);
}
