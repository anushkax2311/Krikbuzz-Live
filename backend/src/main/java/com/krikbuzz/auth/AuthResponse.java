package com.krikbuzz.auth;

import com.krikbuzz.user.UserView;

record AuthResponse(String token, UserView user) {
}
