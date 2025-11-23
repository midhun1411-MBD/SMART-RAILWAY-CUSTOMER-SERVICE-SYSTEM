package com.example.smartrailway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@SpringBootApplication
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api")
public class SmartRailwayApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartRailwayApplication.class, args);
    }

    // --- Models ---

    static class User {
        private String userId;
        private String username;
        private String password;
        private String role;

        public User() {}

        public User(String userId, String username, String password, String role) {
            this.userId = userId;
            this.username = username;
            this.password = password;
            this.role = role;
        }

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }

    static class Issue {
        private String issueId;
        private String userId;
        private String username;
        private String description;
        private String status;
        private List<String> statusHistory;

        public Issue() {}

        public Issue(String issueId, String userId, String username, String description, String status, List<String> statusHistory) {
            this.issueId = issueId;
            this.userId = userId;
            this.username = username;
            this.description = description;
            this.status = status;
            this.statusHistory = statusHistory;
        }

        public String getIssueId() { return issueId; }
        public void setIssueId(String issueId) { this.issueId = issueId; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public List<String> getStatusHistory() { return statusHistory; }
        public void setStatusHistory(List<String> statusHistory) { this.statusHistory = statusHistory; }
    }

    // --- Data Stores and Counters ---

    private Map<String, User> users = new HashMap<>();
    private Map<String, Issue> issues = new HashMap<>();

    private AtomicInteger userIdCounter = new AtomicInteger(3);
    private AtomicInteger issueIdCounter = new AtomicInteger(3);

    @PostConstruct
    public void init() {
        users.put("alice", new User("U1", "alice", "1234", "customer"));
        users.put("bob", new User("U2", "bob", "5678", "staff"));

        Issue i1 = new Issue("I1", "U1", "alice", "late train", "Open", new ArrayList<>(List.of("Open: Issue created")));
        Issue i2 = new Issue("I2", "U1", "alice", "ac not working", "Open", new ArrayList<>(List.of("Open: Issue created")));

        issues.put(i1.getIssueId(), i1);
        issues.put(i2.getIssueId(), i2);
    }

    // --- API Endpoints ---

    // Login Endpoint
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        User user = users.get(username);
        if (user != null && user.getPassword().equals(password)) {
            return ResponseEntity.ok(Map.of("success", true, "user", user));
        } else {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Invalid username or password."));
        }
    }

    // Register Endpoint
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String role = body.get("role");

        if (username == null || password == null || password.length() < 4) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid username or password."));
        }
        if (users.containsKey(username)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Username already exists."));
        }
        String userId = "U" + userIdCounter.getAndIncrement();
        User user = new User(userId, username, password, role);
        users.put(username, user);
        return ResponseEntity.ok(Map.of("success", true, "message", "Registered successfully!"));
    }

    // Submit Issue Endpoint
    @PostMapping("/issues")
    public ResponseEntity<?> submitIssue(@RequestBody Map<String, String> body) {
        String userId = body.get("userId");
        String username = body.get("username");
        String description = body.get("description");

        if (description == null || description.trim().length() < 2) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Please describe your issue."));
        }
        String issueId = "I" + issueIdCounter.getAndIncrement();
        Issue issue = new Issue(issueId, userId, username, description, "Open", new ArrayList<>(List.of("Open: Issue created")));
        issues.put(issueId, issue);
        return ResponseEntity.ok(Map.of("success", true, "issue", issue));
    }

    // Get Issues by User
    @GetMapping("/issues/user/{userId}")
    public ResponseEntity<List<Issue>> getUserIssues(@PathVariable String userId) {
        List<Issue> userIssues = issues.values().stream()
                .filter(i -> i.getUserId().equals(userId))
                .collect(Collectors.toList());
        return ResponseEntity.ok(userIssues);
    }

    // Get All Issues (staff)
    @GetMapping("/issues")
    public ResponseEntity<List<Issue>> getAllIssues() {
        return ResponseEntity.ok(new ArrayList<>(issues.values()));
    }

    // Mark Issue Closed
    @PostMapping("/issues/{issueId}/close")
    public ResponseEntity<?> closeIssue(@PathVariable String issueId) {
        Issue issue = issues.get(issueId);
        if (issue != null && "Open".equals(issue.getStatus())) {
            issue.setStatus("Closed");
            issue.getStatusHistory().add("Closed: Marked by staff");
            return ResponseEntity.ok(Map.of("success", true, "issue", issue));
        } else {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Issue not found or already closed."));
        }
    }
}
