package com.revisia.auth.seed;

import com.revisia.auth.model.Role;
import com.revisia.auth.model.User;
import com.revisia.auth.repository.UserRepository;
import net.datafaker.Faker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Données de test générées aléatoirement au premier démarrage (base vide) :
 * 3 enseignants (ids 1 à 3) + 40 étudiants (ids 4 à 43). Mot de passe commun : "password".
 * Comptes de démonstration : prof@revisia.dz et etudiant@revisia.dz.
 */
@Component
public class UserSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UserSeeder.class);
    public static final int STUDENT_COUNT = 40;
    private static final List<String> PROGRAMS = List.of(
            "Licence 3 Informatique", "Master 1 Génie Logiciel", "Master 1 Systèmes d'Information",
            "Licence 2 Informatique", "Master 2 Intelligence Artificielle");

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserSeeder(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        String hash = encoder.encode("password");

        // Enseignants (ids 1, 2, 3)
        users.save(user("Karim", "Benali", "prof@revisia.dz", Role.TEACHER, null, hash));
        users.save(user("Nadia", "Haddad", "n.haddad@revisia.dz", Role.TEACHER, null, hash));
        users.save(user("Yacine", "Meziane", "y.meziane@revisia.dz", Role.TEACHER, null, hash));

        // Étudiant de démonstration (id 4) + 39 étudiants aléatoires
        users.save(user("Amina", "Saidi", "etudiant@revisia.dz", Role.STUDENT, PROGRAMS.get(0), hash));
        Faker faker = new Faker(Locale.FRENCH, new Random(42));
        int created = 1;
        while (created < STUDENT_COUNT) {
            String first = faker.name().firstName();
            String last = faker.name().lastName();
            String email = slug(first) + "." + slug(last) + created + "@etu.revisia.dz";
            if (users.existsByEmailIgnoreCase(email)) continue;
            users.save(user(first, last, email, Role.STUDENT, PROGRAMS.get(faker.random().nextInt(PROGRAMS.size())), hash));
            created++;
        }
        log.info("Seed auth-service : {} enseignants, {} étudiants", users.countByRole(Role.TEACHER), users.countByRole(Role.STUDENT));
    }

    private User user(String first, String last, String email, Role role, String program, String hash) {
        User u = new User();
        u.setFirstName(first);
        u.setLastName(last);
        u.setEmail(email);
        u.setRole(role);
        u.setProgram(program);
        u.setPasswordHash(hash);
        return u;
    }

    private static String slug(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("[^A-Za-z]", "").toLowerCase();
    }
}
