package de.gruppe05.messenger.communication;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import de.gruppe05.messenger.security.AuthUser;
import de.gruppe05.messenger.user.UserDtos.UserSummary;

/**
 * GET /api/contacts – alle Personen, die der eingeloggte Benutzer anschreiben darf.
 * Wird in der App für "Neuer Chat" und "Mitglieder hinzufügen" verwendet.
 */
@RestController
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping("/api/contacts")
    public List<UserSummary> contacts(@AuthenticationPrincipal AuthUser me) {
        return contactService.contactsOf(me.id());
    }
}
