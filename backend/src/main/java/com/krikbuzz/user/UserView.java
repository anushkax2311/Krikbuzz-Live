package com.krikbuzz.user;

/** The only shape of a user that leaves this module. It has no password hash. */
public record UserView(long id, String email, String name, Role role) {
}
