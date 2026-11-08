package ca.mcgill.ecse321.hardwarestoremanagement.config;

import java.io.Serializable;

/** Immutable account identity and credential revision captured when login succeeds. */
public record AccountSessionIdentity(int accountId, long authenticationVersion)
    implements Serializable {}
