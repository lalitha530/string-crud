package com.example.dynamicApi.controllers;

import com.example.dynamicApi.models.User;
import com.example.dynamicApi.models.Post;
import com.example.dynamicApi.models.Role;
import com.example.dynamicApi.repositories.RoleRepository;
import com.example.dynamicApi.repositories.PostRepository;
import com.example.dynamicApi.services.DynamicApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/dynamic")
public class DynamicApiController {

    @Autowired
    private DynamicApiService dynamicApiService;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PostRepository postRepository;

    private final Map<String, Class<?>> entityMap = Map.of(
            "user", User.class,
            "post", Post.class,
            "role", Role.class
    );

    @GetMapping("/{modelName}")
    public ResponseEntity<?> listOrShow(
            @PathVariable String modelName,
            @RequestParam(required = false) Long id,
            @RequestParam Map<String, Object> allParams
    ) {
        try {
            Class<?> entityClass = entityMap.get(modelName.toLowerCase());
            if (entityClass == null)
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid model: " + modelName));

            if (id != null)
                return dynamicApiService.handle(entityClass, "show", Map.of("id", id));

            return dynamicApiService.handle(entityClass, "list", allParams);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{modelName}/list")
    public ResponseEntity<?> listWithBody(
            @PathVariable String modelName,
            @RequestBody Map<String, Object> payload
    ) {
        try {
            Class<?> entityClass = entityMap.get(modelName.toLowerCase());
            if (entityClass == null)
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid model: " + modelName));

            return dynamicApiService.handle(entityClass, "list", payload);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{modelName}")
    public ResponseEntity<?> create(
            @PathVariable String modelName,
            @RequestBody Map<String, Object> payload
    ) {
        try {
            Class<?> entityClass = entityMap.get(modelName.toLowerCase());
            if (entityClass == null)
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid model: " + modelName));

            if ("user".equalsIgnoreCase(modelName)) {
                // Resolve roles
                if (payload.containsKey("roles")) {
                    Set<Role> roles = new HashSet<>();
                    for (Object roleObj : (List<?>) payload.get("roles")) {
                        Long roleId = Long.parseLong(((Map<?, ?>) roleObj).get("id").toString());
                        Role role = roleRepository.findById(roleId)
                                .orElseThrow(() -> new RuntimeException("Role not found: " + roleId));
                        roles.add(role);
                    }
                    payload.put("roles", roles);
                }

                // Resolve posts
                if (payload.containsKey("posts")) {
                    Set<Post> posts = new HashSet<>();
                    for (Object postObj : (List<?>) payload.get("posts")) {
                        Long postId = Long.parseLong(((Map<?, ?>) postObj).get("id").toString());
                        Post post = postRepository.findById(postId)
                                .orElseThrow(() -> new RuntimeException("Post not found: " + postId));
                        posts.add(post);
                    }
                    payload.put("posts", posts);
                }
            }

            return dynamicApiService.handle(entityClass, "create", payload);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{modelName}")
    public ResponseEntity<?> update(
            @PathVariable String modelName,
            @RequestBody Map<String, Object> payload
    ) {
        try {
            Class<?> entityClass = entityMap.get(modelName.toLowerCase());
            if (entityClass == null)
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid model: " + modelName));

            return dynamicApiService.handle(entityClass, "update", payload);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{modelName}")
    public ResponseEntity<?> delete(
            @PathVariable String modelName,
            @RequestBody Map<String, Object> payload
    ) {
        try {
            Class<?> entityClass = entityMap.get(modelName.toLowerCase());
            if (entityClass == null)
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid model: " + modelName));

            return dynamicApiService.handle(entityClass, "delete", payload);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}
