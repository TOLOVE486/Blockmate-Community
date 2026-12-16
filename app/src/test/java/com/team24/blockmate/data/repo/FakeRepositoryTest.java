package com.team24.blockmate.data.repo;

/** Runs the shared repository contract against the in-memory implementation. */
public class FakeRepositoryTest extends RepositoryContractTest {

    @Override
    protected BlockmateRepository createRepository(LedgerBootstrap bootstrap) {
        return new FakeRepository(TODAY, bootstrap);
    }
}
