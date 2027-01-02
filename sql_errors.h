/* JDBC distinguishes a chain of failures from the cause of each failure. */
static int sql_error_type(const char *owner) {
  if (strncmp(owner, "java.sql.", 9)) {
    return 0;
  }
  static const char *types[] = {"SQLClientInfoException",
                                "SQLDataException",
                                "SQLException",
                                "SQLFeatureNotSupportedException",
                                "SQLIntegrityConstraintViolationException",
                                "SQLInvalidAuthorizationSpecException",
                                "SQLNonTransientConnectionException",
                                "SQLNonTransientException",
                                "SQLRecoverableException",
                                "SQLSyntaxErrorException",
                                "SQLTimeoutException",
                                "SQLTransactionRollbackException",
                                "SQLTransientConnectionException",
                                "SQLTransientException",
                                "SQLWarning",
                                "BatchUpdateException",
                                "DataTruncation",
                                NULL};
  for (int i = 0; types[i]; i++) {
    if (!strcmp(types[i], owner + 9)) {
      return 1;
    }
  }
  return 0;
}
