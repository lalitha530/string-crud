package com.example.dynamicApi.services;

import com.example.dynamicApi.repositories.PostRepository;
import com.example.dynamicApi.repositories.RoleRepository;
import com.example.dynamicApi.repositories.UserRepository;
import com.example.dynamicApi.utils.FilterUtils;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class DynamicApiService {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PostRepository postRepository;

    private final Map<String, JpaRepository<?, Long>> repoMap = new HashMap<>();
    private final Map<String, JpaSpecificationExecutor<?>> specRepoMap = new HashMap<>();
    private final Map<String, Class<?>> modelClassMap = new HashMap<>();

    @PostConstruct
    public void init() {
        repoMap.put("user", userRepository);
        specRepoMap.put("user", userRepository);
        modelClassMap.put("user", com.example.dynamicApi.models.User.class);

        repoMap.put("role", roleRepository);
        specRepoMap.put("role", roleRepository);
        modelClassMap.put("role", com.example.dynamicApi.models.Role.class);

        repoMap.put("post", postRepository);
        specRepoMap.put("post", postRepository);
        modelClassMap.put("post", com.example.dynamicApi.models.Post.class);
    }

    @Transactional
    public ResponseEntity<?> handle(Class<?> modelClass, String action, Map<String, Object> payload) {
        String modelName = modelClass.getSimpleName().toLowerCase();

        JpaRepository repo = repoMap.get(modelName);
        JpaSpecificationExecutor specRepo = specRepoMap.get(modelName);

        return switch (action.toLowerCase()) {
            case "list" -> {
                int offset = FilterUtils.getOffset(payload);
                int limit = FilterUtils.getLimit(payload);
                Sort sort = FilterUtils.getSort(payload);
                Specification<Object> spec = FilterUtils.buildSpecification(payload, modelClass);
                Page<?> page = specRepo.findAll(spec, PageRequest.of(offset, limit, sort));
                yield ResponseEntity.ok(page);
            }

            case "show" -> {
                Long id = Long.parseLong(payload.get("id").toString());
                Object entity = repo.findById(id).orElse(null);
                yield entity != null
                        ? ResponseEntity.ok(entity)
                        : ResponseEntity.status(404).body(Map.of("error", "Entity not found"));
            }

            case "create" -> {
                try {
                    Object entity = FilterUtils.convertToEntity(payload, modelClass);
                    yield ResponseEntity.ok(repo.save(entity));
                } catch (Exception e) {
                    yield ResponseEntity.badRequest().body(Map.of("error", "Create failed", "details", e.getMessage()));
                }
            }

            case "update" -> {
                try {
                    Long id = Long.parseLong(payload.get("id").toString());
                    Object existing = repo.findById(id).orElse(null);
                    if (existing == null)
                        yield ResponseEntity.status(404).body(Map.of("error", "Entity not found"));

                    Object updated = FilterUtils.convertToEntity(payload, modelClass);
                    BeanUtils.copyProperties(updated, existing, "id");
                    yield ResponseEntity.ok(repo.save(existing));
                } catch (Exception e) {
                    yield ResponseEntity.badRequest().body(Map.of("error", "Update failed", "details", e.getMessage()));
                }
            }

            case "delete" -> {
                try {
                    Long id = Long.parseLong(payload.get("id").toString());
                    if (!repo.existsById(id))
                        yield ResponseEntity.status(404).body(Map.of("error", "Entity not found"));
                    repo.deleteById(id);
                    yield ResponseEntity.ok(Map.of("message", "Deleted"));
                } catch (Exception e) {
                    yield ResponseEntity.badRequest().body(Map.of("error", "Delete failed", "details", e.getMessage()));
                }
            }

            default -> ResponseEntity.badRequest().body(Map.of("error", "Unsupported action: " + action));
        };
    }

    public Class<?> getModelClass(String modelName) {
        return modelClassMap.get(modelName.toLowerCase());
    }
}
