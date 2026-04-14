package com.nces.taskmanager.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nces.taskmanager.model.dto.task.TaskCreateRequestDto;
import com.nces.taskmanager.model.dto.task.TaskUpdateRequestDto;
import com.nces.taskmanager.model.dto.user.LoginRequestDto;
import com.nces.taskmanager.model.dto.user.RefreshTokenRequestDto;
import com.nces.taskmanager.model.dto.user.RegisterRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationRequestDto;
import com.nces.taskmanager.model.entity.Role;
import com.nces.taskmanager.model.entity.Task;
import com.nces.taskmanager.model.entity.TaskPriority;
import com.nces.taskmanager.model.entity.TaskStatus;
import com.nces.taskmanager.model.entity.User;
import com.nces.taskmanager.repository.TaskRepository;
import com.nces.taskmanager.repository.UserRepository;
import com.nces.taskmanager.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TaskManagerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void registerShouldCreateUserAndReturnToken() throws Exception {
        RegisterRequestDto request = new RegisterRequestDto(
                "alice",
                "alice@example.com",
                "secret123"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.user.id").isNumber())
                .andExpect(jsonPath("$.user.username").value("alice"))
                .andExpect(jsonPath("$.user.email").value("alice@example.com"))
                .andExpect(jsonPath("$.user.role").value("USER"));
    }

    @Test
    void loginShouldReturnTokenForValidCredentials() throws Exception {
        User user = userRepository.save(User.builder()
                .username("alice")
                .email("alice@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        LoginRequestDto request = new LoginRequestDto(user.getUsername(), "secret123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.user.id").value(user.getId()))
                .andExpect(jsonPath("$.user.username").value("alice"));
    }

    @Test
    void validateShouldConfirmTokenMetadata() throws Exception {
        User user = userRepository.save(User.builder()
                .username("alice")
                .email("alice@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        String token = jwtService.generateAccessToken(user);

        mockMvc.perform(post("/api/auth/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TokenValidationRequestDto(token))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.tokenType").value("access"))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());
    }

    @Test
    void refreshShouldReturnNewTokenPairWhenRefreshTokenIsValid() throws Exception {
        User user = userRepository.save(User.builder()
                .username("alice")
                .email("alice@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        String refreshToken = jwtService.generateRefreshToken(user);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequestDto(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.user.username").value("alice"));
    }

    @Test
    void createTaskShouldRequireAuthentication() throws Exception {
        TaskCreateRequestDto request = new TaskCreateRequestDto(
                "Secure task",
                "Should not be created without token",
                TaskStatus.TODO,
                TaskPriority.LOW,
                null
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerUiShouldBeAccessibleWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().isFound());
    }

    @Test
    void createTaskShouldPersistTaskForAuthenticatedUser() throws Exception {
        User author = userRepository.save(User.builder()
                .username("author")
                .email("author@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        String token = jwtService.generateAccessToken(author);
        TaskCreateRequestDto request = new TaskCreateRequestDto(
                "Implement integration tests",
                "Cover auth and tasks flow",
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH,
                null
        );

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Implement integration tests"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.author.id").value(author.getId()))
                .andExpect(jsonPath("$.assignee").doesNotExist());
    }

    @Test
    void updateTaskShouldReturnForbiddenForNonAuthor() throws Exception {
        User author = userRepository.save(User.builder()
                .username("author")
                .email("author@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());
        User anotherUser = userRepository.save(User.builder()
                .username("another")
                .email("another@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        Task task = taskRepository.save(Task.builder()
                .title("Protected task")
                .description("Only author can update")
                .status(TaskStatus.TODO)
                .priority(TaskPriority.MEDIUM)
                .author(author)
                .assignee(null)
                .build());

        String token = jwtService.generateAccessToken(anotherUser);
        TaskUpdateRequestDto request = new TaskUpdateRequestDto(
                "Updated title",
                "Updated description",
                TaskStatus.DONE,
                TaskPriority.HIGH,
                null
        );

        mockMvc.perform(put("/api/tasks/{id}", task.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only task author or admin can modify this task"));
    }

    @Test
    void getTasksShouldApplyStatusFilter() throws Exception {
        User author = userRepository.save(User.builder()
                .username("author")
                .email("author@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        taskRepository.save(Task.builder()
                .title("Todo task")
                .description("Should be returned")
                .status(TaskStatus.TODO)
                .priority(TaskPriority.LOW)
                .author(author)
                .build());

        taskRepository.save(Task.builder()
                .title("Done task")
                .description("Should be filtered out")
                .status(TaskStatus.DONE)
                .priority(TaskPriority.HIGH)
                .author(author)
                .build());

        String token = jwtService.generateAccessToken(author);

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .param("status", "TODO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Todo task"))
                .andExpect(jsonPath("$[0].status").value("TODO"));
    }

    @Test
    void createTaskShouldReturnBadRequestForInvalidEnumInRequestBody() throws Exception {
        User author = userRepository.save(User.builder()
                .username("author")
                .email("author@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        String token = jwtService.generateAccessToken(author);

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Broken task",
                                  "description": "Bad enum value",
                                  "status": "INVALID_STATUS",
                                  "priority": "LOW",
                                  "assigneeId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is malformed or contains invalid field values"));
    }

    @Test
    void getTasksShouldReturnBadRequestForInvalidStatusFilter() throws Exception {
        User author = userRepository.save(User.builder()
                .username("author")
                .email("author@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.USER)
                .build());

        String token = jwtService.generateAccessToken(author);

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .param("status", "INVALID_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'status'"));
    }
}
