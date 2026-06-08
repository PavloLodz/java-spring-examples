
# Run only unit tests
```
mvn test
```

# Run only integration tests
```
mvn verify -DskipTests=true -DskipITs=false
```

# Run all tests (unit + integration)
```
mvn verify
```

# Run integration tests with profile
```
mvn verify -Pintegration-tests
```

# Skip integration tests
```
mvn verify -Pskip-integration-tests
```