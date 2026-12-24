package com.velora.userservice.service;

import com.velora.userservice.dto.*;
import com.velora.userservice.entity.*;
import com.velora.userservice.exception.ApiException;
import com.velora.userservice.repository.EmergencyContactRepository;
import com.velora.userservice.repository.PoliceOfficerRepository;
import com.velora.userservice.repository.UserProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class UserService {

    private final UserProfileRepository userRepo;
    private final EmergencyContactRepository contactRepo;
    private final PoliceOfficerRepository policeRepo;
    private final PasswordEncoder passwordEncoder;
    private final Set<String> adminPhones = new HashSet<>();

    public UserService(
            UserProfileRepository userRepo,
            EmergencyContactRepository contactRepo,
            PoliceOfficerRepository policeRepo,
            PasswordEncoder passwordEncoder,
            @Value("${velora.admin.phones:}") String adminPhonesCsv) {
        this.userRepo = userRepo;
        this.contactRepo = contactRepo;
        this.policeRepo = policeRepo;
        this.passwordEncoder = passwordEncoder;
        if (adminPhonesCsv != null) {
            for (String p : adminPhonesCsv.split(",")) {
                if (!p.isBlank()) this.adminPhones.add(p.trim());
            }
        }
    }

    public List<UserProfile> listAllUsers() {
        return userRepo.findAll();
    }

    public UserProfile registerWithPassword(EnsureUserRequest req) {
        String phone = req.getPhone() == null ? "" : req.getPhone().trim();
        if (phone.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        UserProfile profile = userRepo.findByPhone(phone).orElseGet(() -> {
            UserProfile created = new UserProfile();
            created.setPhone(phone);
            created.setRole(adminPhones.contains(phone) ? UserRole.ADMIN : UserRole.USER);
            return created;
        });
        if (profile.isPhoneVerified() && profile.getPasswordHash() != null && !profile.getPasswordHash().isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Mobile number is already registered. Please login with your password.");
        }
        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            profile.setFullName(req.getFullName().trim());
        }
        if (req.getEmail() != null) {
            profile.setEmail(req.getEmail().trim());
        }
        profile.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        profile.setPhoneVerified(false);
        profile.setUpdatedAt(Instant.now());
        return userRepo.save(profile);
    }

    public UserProfile markPhoneVerified(String phone) {
        UserProfile profile = getOrCreateByPhone(phone);
        profile.setPhoneVerified(true);
        profile.setUpdatedAt(Instant.now());
        return userRepo.save(profile);
    }

    public UserProfile verifyUserCredentials(String identifier, String password) {
        String clean = identifier == null ? "" : identifier.trim();
        if (clean.isEmpty() || password == null || password.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mobile/email and password are required");
        }
        String normPhone = clean.replaceAll("[\\s\\-()]", "");
        if (normPhone.matches("^[6-9]\\d{9}$")) normPhone = "+91" + normPhone;
        else if (normPhone.matches("^91[6-9]\\d{9}$")) normPhone = "+" + normPhone;

        UserProfile profile = userRepo.findByPhone(normPhone)
                .or(() -> userRepo.findByEmailIgnoreCase(clean))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account not found. Please Sign Up first."));

        if (profile.getRole() == UserRole.POLICE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Police officers must sign in via the Police Login portal.");
        }
        if (!profile.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is deactivated");
        }
        if (profile.getPasswordHash() == null || profile.getPasswordHash().isEmpty()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "No password set for this account yet. Use Forgot Password / OTP verification.");
        }
        if (!passwordEncoder.matches(password, profile.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid password");
        }
        if (!profile.isPhoneVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Mobile OTP verification pending. Please complete Sign Up verification.");
        }
        return profile;
    }

    public UserProfile resetUserPassword(String phone, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        UserProfile profile = getOrCreateByPhone(phone);
        profile.setPasswordHash(passwordEncoder.encode(newPassword));
        profile.setPhoneVerified(true);
        profile.setUpdatedAt(Instant.now());
        return userRepo.save(profile);
    }

    public UserProfile ensureUser(EnsureUserRequest req) {
        String phone = req.getPhone() == null ? "" : req.getPhone().trim();
        if (phone.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }
        return userRepo.findByPhone(phone).map(existing -> {
            boolean dirty = false;
            if (req.getFullName() != null && !req.getFullName().isBlank()) {
                existing.setFullName(req.getFullName().trim());
                dirty = true;
            }
            if (req.getEmail() != null && !req.getEmail().isBlank()) {
                existing.setEmail(req.getEmail().trim());
                dirty = true;
            }
            if (dirty) {
                existing.setUpdatedAt(Instant.now());
                return userRepo.save(existing);
            }
            return existing;
        }).orElseGet(() -> {
            UserProfile p = new UserProfile();
            p.setPhone(phone);
            p.setFullName(req.getFullName() != null && !req.getFullName().isBlank() ? req.getFullName().trim() : "Velora User");
            p.setEmail(req.getEmail() != null ? req.getEmail().trim() : "");
            p.setRole(adminPhones.contains(phone) ? UserRole.ADMIN : UserRole.USER);
            return userRepo.save(p);
        });
    }

    public Map<String, Object> getProfileWithContacts(String phone) {
        UserProfile profile = getOrCreateByPhone(phone);
        List<EmergencyContact> contacts = contactRepo.findByUserPhoneOrderByCreatedAtAsc(phone);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", profile.getId());
        res.put("fullName", profile.getFullName());
        res.put("phone", profile.getPhone());
        res.put("email", profile.getEmail());
        res.put("role", profile.getRole().name());
        res.put("active", profile.isActive());
        res.put("createdAt", profile.getCreatedAt());
        res.put("updatedAt", profile.getUpdatedAt());
        res.put("emergencyContacts", contacts);
        return res;
    }

    public UserProfile updateProfile(String phone, UpdateProfileRequest req) {
        UserProfile profile = getOrCreateByPhone(phone);
        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            profile.setFullName(req.getFullName().trim());
        }
        if (req.getEmail() != null) {
            profile.setEmail(req.getEmail().trim());
        }
        profile.setUpdatedAt(Instant.now());
        return userRepo.save(profile);
    }

    public UserProfile updateRole(String phone, String roleStr) {
        UserRole role;
        try {
            role = UserRole.valueOf(roleStr.trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Role must be USER, ADMIN, or POLICE");
        }
        UserProfile profile = getOrCreateByPhone(phone);
        profile.setRole(role);
        profile.setUpdatedAt(Instant.now());
        return userRepo.save(profile);
    }

    public UserProfile updateStatus(String phone, boolean active) {
        UserProfile profile = getOrCreateByPhone(phone);
        profile.setActive(active);
        profile.setUpdatedAt(Instant.now());
        return userRepo.save(profile);
    }

    public List<EmergencyContact> listContacts(String phone) {
        return contactRepo.findByUserPhoneOrderByCreatedAtAsc(phone);
    }

    public EmergencyContact addContact(String userPhone, ContactRequest req) {
        UserProfile user = getOrCreateByPhone(userPhone);
        EmergencyContact contact = new EmergencyContact();
        contact.setUser(user);
        contact.setName(req.getName().trim());
        contact.setPhone(req.getPhone().trim());
        contact.setRelationship(req.getRelationship() != null && !req.getRelationship().isBlank()
                ? req.getRelationship().trim() : "Family");
        return contactRepo.save(contact);
    }

    public EmergencyContact updateContact(String userPhone, String contactId, ContactRequest req) {
        EmergencyContact contact = contactRepo.findByIdAndUserPhone(contactId, userPhone)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Emergency contact not found"));
        contact.setName(req.getName().trim());
        contact.setPhone(req.getPhone().trim());
        if (req.getRelationship() != null && !req.getRelationship().isBlank()) {
            contact.setRelationship(req.getRelationship().trim());
        }
        contact.setUpdatedAt(Instant.now());
        return contactRepo.save(contact);
    }

    @Transactional
    public void deleteContact(String userPhone, String contactId) {
        EmergencyContact contact = contactRepo.findByIdAndUserPhone(contactId, userPhone)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Emergency contact not found"));
        contactRepo.delete(contact);
    }

    // ---- Police Officer Management ----

    @Transactional
    public PoliceOfficer createPoliceOfficer(CreatePoliceRequest req) {
        String officialId = req.getOfficialPoliceId().trim().toUpperCase();
        String phone = req.getContactNumber().trim();
        if (policeRepo.findByOfficialPoliceIdIgnoreCase(officialId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Official Police ID already exists: " + officialId);
        }
        if (userRepo.findByPhone(phone).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Phone number is already registered: " + phone);
        }

        UserProfile user = new UserProfile();
        user.setFullName(req.getFullName().trim());
        user.setPhone(phone);
        user.setEmail(req.getEmail().trim());
        user.setRole(UserRole.POLICE);
        user.setActive(req.isApproved());
        user = userRepo.save(user);

        PoliceOfficer officer = new PoliceOfficer();
        officer.setUser(user);
        officer.setOfficialPoliceId(officialId);
        officer.setFullName(req.getFullName().trim());
        officer.setEmail(req.getEmail().trim());
        officer.setContactNumber(phone);
        officer.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        officer.setDesignation(req.getDesignation() != null && !req.getDesignation().isBlank() ? req.getDesignation().trim() : "Inspector");
        officer.setPoliceStation(req.getPoliceStation() != null && !req.getPoliceStation().isBlank() ? req.getPoliceStation().trim() : "Central Station");
        officer.setDistrict(req.getDistrict() != null && !req.getDistrict().isBlank() ? req.getDistrict().trim() : "Namakkal");
        officer.setAccountStatus(req.isApproved() ? "APPROVED" : "PENDING_APPROVAL");
        return policeRepo.save(officer);
    }

    public List<PoliceOfficer> listPoliceOfficers() {
        return policeRepo.findAllByOrderByCreatedAtDesc();
    }

    public PoliceOfficer getPoliceOfficerById(String id) {
        return policeRepo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Police officer not found"));
    }

    @Transactional
    public PoliceOfficer approveOrUpdatePoliceStatus(String officerId, String status) {
        String norm = status == null ? "APPROVED" : status.trim().toUpperCase();
        if (!Set.of("APPROVED", "PENDING_APPROVAL", "SUSPENDED").contains(norm)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Account status must be APPROVED, PENDING_APPROVAL, or SUSPENDED");
        }
        PoliceOfficer officer = getPoliceOfficerById(officerId);
        officer.setAccountStatus(norm);
        officer.setUpdatedAt(Instant.now());
        officer.getUser().setActive("APPROVED".equals(norm));
        officer.getUser().setUpdatedAt(Instant.now());
        userRepo.save(officer.getUser());
        return policeRepo.save(officer);
    }

    public Map<String, Object> verifyPoliceCredentials(String officialPoliceId, String identifier, String password) {
        PoliceOfficer officer = policeRepo.findByOfficialPoliceIdIgnoreCase(officialPoliceId.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Police ID or credentials"));

        String idClean = identifier == null ? "" : identifier.trim();
        boolean identifierMatches = idClean.equalsIgnoreCase(officer.getEmail()) || idClean.equals(officer.getContactNumber());
        if (!identifierMatches || !passwordEncoder.matches(password, officer.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Police ID, contact/email, or password");
        }
        if (!"APPROVED".equalsIgnoreCase(officer.getAccountStatus()) || !officer.getUser().isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Police account is awaiting Admin approval or has been suspended");
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("officerId", officer.getId());
        out.put("userId", officer.getUser().getId());
        out.put("officialPoliceId", officer.getOfficialPoliceId());
        out.put("fullName", officer.getFullName());
        out.put("email", officer.getEmail());
        out.put("phone", officer.getContactNumber());
        out.put("designation", officer.getDesignation());
        out.put("policeStation", officer.getPoliceStation());
        out.put("district", officer.getDistrict());
        out.put("accountStatus", officer.getAccountStatus());
        out.put("role", "POLICE");
        return out;
    }

    public void resetPolicePassword(String officialPoliceId, String identifier, String newPassword) {
        PoliceOfficer officer = policeRepo.findByOfficialPoliceIdIgnoreCase(officialPoliceId.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Police officer not found"));
        String idClean = identifier == null ? "" : identifier.trim();
        if (!idClean.equalsIgnoreCase(officer.getEmail()) && !idClean.equals(officer.getContactNumber())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Email or mobile does not match registered officer");
        }
        officer.setPasswordHash(passwordEncoder.encode(newPassword));
        officer.setUpdatedAt(Instant.now());
        policeRepo.save(officer);
    }

    public PoliceOfficer getPoliceProfileByOfficerIdOrPhone(String officerId, String phone) {
        if (officerId != null && !officerId.isBlank()) {
            var opt = policeRepo.findById(officerId);
            if (opt.isPresent()) return opt.get();
        }
        if (phone != null && !phone.isBlank()) {
            return policeRepo.findByUserPhone(phone)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Police profile not found"));
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
    }

    public PoliceOfficer updatePermittedPoliceProfile(String officerId, String phone, UpdatePoliceProfileRequest req) {
        PoliceOfficer officer = getPoliceProfileByOfficerIdOrPhone(officerId, phone);
        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            officer.setFullName(req.getFullName().trim());
            officer.getUser().setFullName(req.getFullName().trim());
        }
        if (req.getEmail() != null && !req.getEmail().isBlank()) {
            officer.setEmail(req.getEmail().trim());
            officer.getUser().setEmail(req.getEmail().trim());
        }
        if (req.getContactNumber() != null && !req.getContactNumber().isBlank()) {
            officer.setContactNumber(req.getContactNumber().trim());
        }
        officer.setUpdatedAt(Instant.now());
        userRepo.save(officer.getUser());
        return policeRepo.save(officer);
    }

    private UserProfile getOrCreateByPhone(String phone) {
        String clean = phone == null ? "" : phone.trim();
        if (clean.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }
        return userRepo.findByPhone(clean).orElseGet(() -> {
            UserProfile p = new UserProfile();
            p.setPhone(clean);
            p.setFullName("Velora User");
            p.setRole(adminPhones.contains(clean) ? UserRole.ADMIN : UserRole.USER);
            return userRepo.save(p);
        });
    }
}
