package cl.krisis.persistence;

/**
 * Application persistence boundary. DemoKrisisAdapter supports local/demo mode;
 * OracleKrisisAdapter currently implements the full relational contract. Catalog reads
 * can move behind CatalogRepositoryPort to MongoDB without changing the REST API.
 */
public interface KrisisRepositoryPort extends CatalogRepositoryPort, AccountRepositoryPort,
        PlaylistRepositoryPort, LocalLibraryRepositoryPort, MembershipRepositoryPort, GamificationRepositoryPort, PaymentRepositoryPort {
}
