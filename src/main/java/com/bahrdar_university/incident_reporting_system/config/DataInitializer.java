package com.bahrdar_university.incident_reporting_system.config;

import com.bahrdar_university.incident_reporting_system.dto.UserDtos;
import com.bahrdar_university.incident_reporting_system.entity.AccountStatus;
import com.bahrdar_university.incident_reporting_system.entity.IncidentCategory;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import com.bahrdar_university.incident_reporting_system.entity.User;
import com.bahrdar_university.incident_reporting_system.repository.CategoryRepository;
import com.bahrdar_university.incident_reporting_system.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
@Component// Spring Boot ውስጥ አንድን Java class Spring Bean እንዲሆን
@Order(1)
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    static final List<String[]> DEFAULT_CATEGORIES = List.of(
            new String[]{"Theft or suspected loss of property", "Stolen or missing personal or university property"},
            new String[]{"Lost and found property", "Items lost on campus or found and handed in"},
            new String[]{"Facility damage or maintenance concern", "Broken, damaged or unsafe facilities and equipment"},
            new String[]{"Fire or smoke concern", "Fire, smoke, burning smell or fire-safety equipment problems"},
            new String[]{"Medical or personal safety concern", "Injuries, health emergencies or personal safety worries"},
            new String[]{"Suspicious or unsafe condition", "Suspicious people, activity or hazardous conditions"},
            new String[]{"Other campus safety concern", "Anything else that affects campus safety"});

    private final CategoryRepository categories;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminName;
    private final String adminPassword;

    public DataInitializer(CategoryRepository categories, UserRepository users, PasswordEncoder encoder,
                           @Value("${ucsirs.bootstrap.admin.email:}") String adminEmail,
                           @Value("${ucsirs.bootstrap.admin.full-name:System Administrator}") String adminName,
                           @Value("${ucsirs.bootstrap.admin.password:}") String adminPassword) {
        this.categories = categories;
        this.users = users;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminName = adminName;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedCategories();
        bootstrapAdmin();
    }

    private void seedCategories() {
        if (categories.count() > 0) {
            return;
        }
        for (String[] def : DEFAULT_CATEGORIES) {
            IncidentCategory c = new IncidentCategory();
            c.setName(def[0]);
            c.setDescription(def[1]);
            c.setActive(true);
            categories.save(c);
        }
        log.info("Seeded {} default incident categories.", DEFAULT_CATEGORIES.size());
    }

    private void bootstrapAdmin() {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warn("No administrator exists. Set ucsirs.bootstrap.admin.email and "
                    + "ucsirs.bootstrap.admin.password (or the UCSIRS_ADMIN_EMAIL / UCSIRS_ADMIN_PASSWORD "
                    + "environment variables) and restart to create the first administrator.");
            return;
        }
        if (!adminPassword.matches(UserDtos.PASSWORD_RULE)) {
            log.error("Bootstrap administrator NOT created: {}", UserDtos.PASSWORD_MESSAGE);
            return;
        }
        User admin = new User();
        admin.setFullName(adminName.trim());
        admin.setEmail(adminEmail.trim().toLowerCase(Locale.ROOT));
        admin.setPasswordHash(encoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        users.save(admin);
        log.info("Created the first administrator account: {}", admin.getEmail());
    }
}
