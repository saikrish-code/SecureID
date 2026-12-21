package com.secureid.security;

/** Answers "who is making this request?". Swap the implementation when login exists. */
public interface CurrentUserProvider {

    String currentUser();
}
