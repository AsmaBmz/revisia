package com.revisia.common;

/**
 * Le gateway valide le JWT puis transmet l'identité aux services via les en-têtes
 * X-User-Id, X-User-Role et X-User-Name. Cette classe centralise les vérifications de rôle.
 */
public final class Roles {

    public static final String TEACHER = "TEACHER";
    public static final String STUDENT = "STUDENT";

    public static final String H_USER_ID = "X-User-Id";
    public static final String H_USER_ROLE = "X-User-Role";
    public static final String H_USER_NAME = "X-User-Name";

    private Roles() {
    }

    public static void requireTeacher(String role) {
        if (!TEACHER.equals(role)) {
            throw ApiException.forbidden("Action réservée aux enseignants");
        }
    }

    public static void requireStudent(String role) {
        if (!STUDENT.equals(role)) {
            throw ApiException.forbidden("Action réservée aux étudiants");
        }
    }
}
