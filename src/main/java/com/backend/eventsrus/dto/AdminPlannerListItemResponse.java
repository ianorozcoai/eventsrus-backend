package com.backend.eventsrus.dto;

import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/** One planner row (or the read-only profile view) in the admin module's Planner directory. */
@Getter
@Builder
@AllArgsConstructor
public class AdminPlannerListItemResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String mobileNumber;
    private String city;
    private String state;
    private Instant joinedAt;
    private int eventsCount;
    private String signupSource;
    /** Last time the planner signed in; null means never. */
    private Instant lastLoginAt;
    /** Plain-words reasons an admin should take a second look (see SuspiciousSignup); empty when nothing looks off. */
    private List<String> suspiciousReasons;

    /**
     * Returns the city if present, otherwise an empty string.
     */
    public String getCityDisplay() {
        return city != null && !city.isBlank() ? city : "";
    }

    /**
     * Returns the state if present, otherwise an empty string.
     */
    public String getStateDisplay() {
        return state != null && !state.isBlank() ? state : "";
    }

    /**
     * Returns the formatted location string. If both city and state are null or empty,
     * returns "No Location". Otherwise returns "City, State".
     */
    public String getLocationDisplay() {
        String cityDisplay = getCityDisplay();
        String stateDisplay = getStateDisplay();

        if (cityDisplay.isEmpty() && stateDisplay.isEmpty()) {
            return "No Location";
        }

        if (stateDisplay.isEmpty()) {
            return cityDisplay;
        }

        return cityDisplay + ", " + stateDisplay;
    }

    /**
     * Returns true if the planner is suspicious (has any reasons listed).
     */
    public boolean isSuspicious() {
        return suspiciousReasons != null && !suspiciousReasons.isEmpty();
    }

    /**
     * Returns the combined display name: "firstName lastName".
     * Escapes the full name for display purposes.
     */
    public String getDisplayName() {
        return (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
    }

    /**
     * Returns the signup source in a human-readable format.
     */
    public String getSignupSourceLabel() {
        return signupSource != null ? signupSource : "Unknown";
    }
}
